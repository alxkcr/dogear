package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import java.util.ArrayDeque;
import java.util.List;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
class SearchReindexJobConfiguration {

    static final String JOB_NAME = "searchReindex";
    static final String INDEX_PARAMETER = "index";

    private static final int CHUNK_SIZE = 500;

    @Bean
    Job searchReindexJob(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            BookIndex bookIndex, ItemReader<CatalogBook> catalogBookReader, ItemWriter<CatalogBook> bookIndexWriter) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .preventRestart()
                .listener(new JobExecutionListener() {
                    @Override
                    public void afterJob(JobExecution execution) {
                        if (execution.getStatus() != BatchStatus.COMPLETED) {
                            try {
                                bookIndex.delete(execution.getJobParameters().getString(INDEX_PARAMETER));
                            } catch (Exception exception) {
                                execution.addFailureException(exception);
                            }
                        }
                    }
                })
                .start(new StepBuilder("createIndex", jobRepository)
                        .tasklet((contribution, context) -> {
                            bookIndex.create(index(context));
                            return RepeatStatus.FINISHED;
                        }, transactionManager)
                        .build())
                .next(indexBooksStep(jobRepository, transactionManager, catalogBookReader, bookIndexWriter))
                .next(new StepBuilder("swapAlias", jobRepository)
                        .tasklet((contribution, context) -> {
                            bookIndex.publish(index(context));
                            return RepeatStatus.FINISHED;
                        }, transactionManager)
                        .build())
                .build();
    }

    private static Step indexBooksStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            ItemReader<CatalogBook> reader, ItemWriter<CatalogBook> writer) {
        return new StepBuilder("indexBooks", jobRepository)
                .<CatalogBook, CatalogBook>chunk(CHUNK_SIZE)
                .reader(reader)
                .writer(writer)
                .transactionManager(transactionManager)
                .build();
    }

    @Bean
    @StepScope
    ItemReader<CatalogBook> catalogBookReader(CatalogBooks catalogBooks) {
        var buffer = new ArrayDeque<CatalogBook>();
        var last = new CatalogBook[1];
        return () -> {
            if (buffer.isEmpty()) {
                buffer.addAll(catalogBooks.page(last[0] == null ? null : last[0].id(), CHUNK_SIZE));
            }
            var next = buffer.poll();
            if (next != null) {
                last[0] = next;
            }
            return next;
        };
    }

    @Bean
    @StepScope
    ItemWriter<CatalogBook> bookIndexWriter(BookIndex bookIndex,
            @Value("#{jobParameters['" + INDEX_PARAMETER + "']}") String index) {
        return chunk -> bookIndex.add(index, chunk.getItems().stream().map(BookDocument::of).toList());
    }

    private static String index(ChunkContext context) {
        return (String) context.getStepContext().getJobParameters().get(INDEX_PARAMETER);
    }
}
