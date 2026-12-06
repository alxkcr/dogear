package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.CatalogBooks.BookCoverId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
class CoverFetchJobConfiguration {

    static final String JOB_NAME = "coverFetch";
    static final String LIMIT_PARAMETER = "limit";
    static final String RUN_PARAMETER = "run";

    private static final Logger log = LoggerFactory.getLogger(CoverFetchJobConfiguration.class);
    private static final int CHUNK_SIZE = 1;
    private static final int PAGE_SIZE = 500;

    @Bean
    Job coverFetchJob(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            ItemReader<BookCoverId> missingCoverReader, CoverFetcher fetcher) {
        ItemProcessor<BookCoverId, BookCoverId> processor = book -> fetcher.fetch(book)
                .filter(status -> status == CoverStatus.STORED)
                .map(status -> book)
                .orElse(null);
        return new JobBuilder(JOB_NAME, jobRepository)
                .preventRestart()
                .start(new StepBuilder("fetchCovers", jobRepository)
                        .<BookCoverId, BookCoverId>chunk(CHUNK_SIZE)
                        .reader(missingCoverReader)
                        .processor(processor)
                        .writer(chunk -> {
                        })
                        .transactionManager(transactionManager)
                        .faultTolerant()
                        .skip(CoverFetchFailedException.class)
                        .skipLimit(Long.MAX_VALUE)
                        .skipListener(new SkipListener<>() {
                            @Override
                            public void onSkipInProcess(BookCoverId book, Throwable failure) {
                                log.warn("Could not fetch the cover of book {}: {}", book.bookId(),
                                        failure.getMessage());
                            }
                        })
                        .build())
                .build();
    }

    @Bean
    @StepScope
    ItemReader<BookCoverId> missingCoverReader(CatalogBooks catalogBooks, CoverRecords records,
            @Value("#{jobParameters['" + LIMIT_PARAMETER + "']}") Long limit) {
        return new MissingCoverReader(catalogBooks, records, PAGE_SIZE, limit == null ? Long.MAX_VALUE : limit);
    }
}
