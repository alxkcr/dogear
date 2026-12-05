package com.alexkuchar.dogear.catalog.importing;

import com.alexkuchar.dogear.catalog.CatalogImported;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
class CatalogImportCompletion implements JobExecutionListener {

    private final ApplicationEventPublisher events;

    CatalogImportCompletion(ApplicationEventPublisher events) {
        this.events = events;
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
            events.publishEvent(new CatalogImported(jobExecution.getId()));
        }
    }
}
