package com.alexkuchar.dogear.catalog.importing;

import com.alexkuchar.dogear.catalog.CatalogImported;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class CatalogImportCompletion implements JobExecutionListener {

    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    CatalogImportCompletion(ApplicationEventPublisher events, PlatformTransactionManager transactionManager) {
        this.events = events;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
            transaction.executeWithoutResult(
                    status -> events.publishEvent(new CatalogImported(jobExecution.getId())));
        }
    }
}
