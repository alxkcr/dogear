package com.alexkuchar.dogear.search;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.stereotype.Component;

@Component
class SearchReindexCleanup implements JobExecutionListener {

    private final BookIndex bookIndex;

    SearchReindexCleanup(BookIndex bookIndex) {
        this.bookIndex = bookIndex;
    }

    @Override
    public void afterJob(JobExecution execution) {
        if (execution.getStatus() != BatchStatus.COMPLETED) {
            try {
                bookIndex.discardUnpublished(
                        execution.getJobParameters().getString(SearchReindexJobConfiguration.INDEX_PARAMETER));
            } catch (Exception exception) {
                execution.addFailureException(exception);
            }
        }
    }
}
