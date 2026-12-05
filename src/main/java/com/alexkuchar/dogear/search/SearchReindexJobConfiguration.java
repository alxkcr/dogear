package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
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
            BookIndex bookIndex, SearchReindexCleanup cleanup, ItemReader<CatalogBook> catalogBookReader,
            ItemWriter<CatalogBook> bookIndexWriter) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .preventRestart()
                .listener(cleanup)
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
        return new CatalogBookReader(catalogBooks, CHUNK_SIZE);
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
