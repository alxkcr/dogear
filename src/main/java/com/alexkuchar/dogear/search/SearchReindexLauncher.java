package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.CatalogImported;
import java.time.Clock;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobExecutionException;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
class SearchReindexLauncher {

    private final Job job;
    private final JobOperator jobOperator;
    private final JobRepository jobRepository;
    private final Clock clock;

    SearchReindexLauncher(Job searchReindexJob, JobOperator jobOperator, JobRepository jobRepository, Clock clock) {
        this.job = searchReindexJob;
        this.jobOperator = jobOperator;
        this.jobRepository = jobRepository;
        this.clock = clock;
    }

    synchronized JobExecution start() throws JobExecutionException {
        if (!jobRepository.findRunningJobExecutions(job.getName()).isEmpty()) {
            throw new SearchReindexAlreadyRunningException();
        }
        var parameters = new JobParametersBuilder()
                .addString(SearchReindexJobConfiguration.INDEX_PARAMETER, BookIndex.INDEX_PREFIX + clock.millis())
                .toJobParameters();
        return jobOperator.start(job, parameters);
    }

    @ApplicationModuleListener(propagation = Propagation.NOT_SUPPORTED)
    void on(CatalogImported event) throws JobExecutionException {
        start();
    }
}
