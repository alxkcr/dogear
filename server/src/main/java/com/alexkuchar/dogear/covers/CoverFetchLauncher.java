package com.alexkuchar.dogear.covers;

import java.util.UUID;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobExecutionException;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.stereotype.Component;

@Component
class CoverFetchLauncher {

    private final Job job;
    private final JobOperator jobOperator;
    private final JobRepository jobRepository;

    CoverFetchLauncher(Job coverFetchJob, JobOperator jobOperator, JobRepository jobRepository) {
        this.job = coverFetchJob;
        this.jobOperator = jobOperator;
        this.jobRepository = jobRepository;
    }

    synchronized JobExecution start(Long limit) throws JobExecutionException {
        if (!jobRepository.findRunningJobExecutions(job.getName()).isEmpty()) {
            throw new CoverFetchAlreadyRunningException();
        }
        var parameters = new JobParametersBuilder()
                .addString(CoverFetchJobConfiguration.RUN_PARAMETER, UUID.randomUUID().toString());
        if (limit != null) {
            parameters.addLong(CoverFetchJobConfiguration.LIMIT_PARAMETER, limit);
        }
        return jobOperator.start(job, parameters.toJobParameters());
    }
}
