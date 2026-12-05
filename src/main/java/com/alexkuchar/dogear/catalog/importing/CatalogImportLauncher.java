package com.alexkuchar.dogear.catalog.importing;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.stereotype.Component;

@Component
class CatalogImportLauncher {

    private final Job job;
    private final JobOperator jobOperator;
    private final JobRepository jobRepository;

    CatalogImportLauncher(Job catalogImportJob, JobOperator jobOperator, JobRepository jobRepository) {
        this.job = catalogImportJob;
        this.jobOperator = jobOperator;
        this.jobRepository = jobRepository;
    }

    synchronized JobExecution start() throws JobRestartException {
        if (!jobRepository.findRunningJobExecutions(job.getName()).isEmpty()) {
            throw new CatalogImportAlreadyRunningException();
        }
        var lastInstance = jobRepository.getLastJobInstance(job.getName());
        if (lastInstance != null) {
            var lastExecution = jobRepository.getLastJobExecution(lastInstance);
            if (lastExecution != null && isResumable(lastExecution.getStatus())) {
                return jobOperator.restart(lastExecution);
            }
        }
        return jobOperator.startNextInstance(job);
    }

    private static boolean isResumable(BatchStatus status) {
        return status == BatchStatus.FAILED || status == BatchStatus.STOPPED;
    }
}
