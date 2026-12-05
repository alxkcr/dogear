package com.alexkuchar.dogear.catalog.importing;

import java.io.BufferedReader;
import java.io.IOException;
import java.time.Clock;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.parameters.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CatalogImportProperties.class)
class CatalogImportJobConfiguration {

    static final String JOB_NAME = "catalogImport";

    private static final Logger log = LoggerFactory.getLogger(CatalogImportJobConfiguration.class);
    private static final int CHUNK_SIZE = 500;
    private static final int REDIRECT_BATCH_SIZE = 1000;

    @Bean
    Job catalogImportJob(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            DumpSource dumps, CatalogImportStore store, CatalogImportProperties properties, Clock clock,
            CatalogImportCompletion completion) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .incrementer(new RunIdIncrementer())
                .listener(completion)
                .start(redirectsStep(jobRepository, transactionManager, dumps, store))
                .next(rankingStep(jobRepository, transactionManager, dumps, store, properties))
                .next(worksStep(jobRepository, transactionManager, dumps, store))
                .next(authorsStep(jobRepository, transactionManager, dumps, store))
                .next(editionsStep(jobRepository, transactionManager, dumps, store, clock))
                .build();
    }

    private static Step redirectsStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            DumpSource dumps, CatalogImportStore store) {
        return new StepBuilder("loadRedirects", jobRepository)
                .tasklet((contribution, context) -> {
                    store.clearRedirects();
                    var pending = new ArrayList<Redirect>(REDIRECT_BATCH_SIZE);
                    try (var lines = dumps.open(DumpSource.REDIRECTS)) {
                        String line;
                        while ((line = lines.readLine()) != null) {
                            var key = DumpRecords.key(line);
                            if (key == null || !(KeyKind.WORK.matches(key) || KeyKind.AUTHOR.matches(key))) {
                                continue;
                            }
                            var redirect = parseOrSkip(line, DumpRecords::redirect);
                            if (redirect == null) {
                                continue;
                            }
                            contribution.incrementReadCount();
                            pending.add(redirect);
                            if (pending.size() == REDIRECT_BATCH_SIZE) {
                                store.addRedirects(pending);
                                contribution.incrementWriteCount(pending.size());
                                pending.clear();
                            }
                        }
                    }
                    store.addRedirects(pending);
                    contribution.incrementWriteCount(pending.size());
                    store.flattenRedirectChains();
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    private static Step rankingStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            DumpSource dumps, CatalogImportStore store, CatalogImportProperties properties) {
        return new StepBuilder("rankWorks", jobRepository)
                .tasklet((contribution, context) -> {
                    store.withWorkRedirects(redirects -> {
                        var top = PopularityRanking.topWorks(
                                lines(dumps, DumpSource.READING_LOG, contribution),
                                lines(dumps, DumpSource.RATINGS, contribution),
                                redirects, properties.topWorks());
                        store.replaceSelection(top);
                        contribution.incrementWriteCount(top.size());
                    });
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    private static Stream<String> lines(DumpSource dumps, String fileName, StepContribution contribution) {
        return Stream.of(fileName)
                .flatMap(name -> {
                    var reader = dumps.open(name);
                    return reader.lines().onClose(() -> closeQuietly(reader));
                })
                .peek(line -> contribution.incrementReadCount());
    }

    private static void closeQuietly(BufferedReader reader) {
        try {
            reader.close();
        } catch (IOException exception) {
            log.debug("Could not close dump stream", exception);
        }
    }

    private static Step worksStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            DumpSource dumps, CatalogImportStore store) {
        var reader = new DumpReader<String>("works", dumps, DumpSource.WORKS, () -> {
            var selection = store.selection();
            return line -> selection.contains(DumpRecords.key(line)) ? line : null;
        });
        ItemProcessor<String, WorkRecord> processor = line -> {
            var work = parseOrSkip(line, DumpRecords::work);
            return work == null || work.title() == null ? null : work;
        };
        return new StepBuilder("importWorks", jobRepository)
                .<String, WorkRecord>chunk(CHUNK_SIZE)
                .reader(reader)
                .processor(processor)
                .writer(chunk -> store.upsertWorks(List.copyOf(chunk.getItems())))
                .transactionManager(transactionManager)
                .build();
    }

    private static Step authorsStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            DumpSource dumps, CatalogImportStore store) {
        var reader = new DumpReader<String>("authors", dumps, DumpSource.AUTHORS, () -> {
            var authors = store.referencedAuthors();
            return line -> authors.contains(DumpRecords.key(line)) ? line : null;
        });
        ItemProcessor<String, AuthorRecord> processor = line -> {
            var author = parseOrSkip(line, DumpRecords::author);
            return author == null || author.name() == null ? null : author;
        };
        return new StepBuilder("importAuthors", jobRepository)
                .<String, AuthorRecord>chunk(CHUNK_SIZE)
                .reader(reader)
                .processor(processor)
                .writer(chunk -> store.upsertAuthors(List.copyOf(chunk.getItems())))
                .transactionManager(transactionManager)
                .build();
    }

    private static Step editionsStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            DumpSource dumps, CatalogImportStore store, Clock clock) {
        var reader = new DumpReader<EditionLine>("editions", dumps, DumpSource.EDITIONS, () -> {
            var aliases = store.selectedWorksByAlias();
            return line -> {
                for (var work : DumpRecords.referencedWorks(line)) {
                    var selected = aliases.get(work);
                    if (selected != null) {
                        return new EditionLine(line, selected);
                    }
                }
                return null;
            };
        });
        ItemProcessor<EditionLine, EditionOfWork> processor = match -> {
            var edition = parseOrSkip(match.line(), DumpRecords::edition);
            if (edition == null) {
                return null;
            }
            var year = edition.publishYear();
            if (year != null && year > Year.now(clock).getValue()) {
                edition = new EditionRecord(edition.key(), edition.workKeys(), edition.isbn13(), edition.publisher(),
                        edition.language(), edition.publishDate(), null, edition.pageCount());
            }
            return new EditionOfWork(edition, match.workKey());
        };
        return new StepBuilder("importEditions", jobRepository)
                .<EditionLine, EditionOfWork>chunk(CHUNK_SIZE)
                .reader(reader)
                .processor(processor)
                .writer(chunk -> store.upsertEditions(List.copyOf(chunk.getItems())))
                .transactionManager(transactionManager)
                .build();
    }

    private static <T> T parseOrSkip(String line, Function<String, T> parser) {
        try {
            return parser.apply(line);
        } catch (RuntimeException exception) {
            log.warn("Skipping unreadable dump record {}: {}", DumpRecords.key(line), exception.getMessage());
            return null;
        }
    }

    record EditionLine(String line, String workKey) {
    }
}
