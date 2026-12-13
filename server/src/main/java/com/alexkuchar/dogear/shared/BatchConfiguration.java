package com.alexkuchar.dogear.shared;

import java.time.Duration;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.boot.batch.autoconfigure.BatchTaskExecutor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;

@Configuration(proxyBeanMethods = false)
class BatchConfiguration {

    private static final Logger log = LoggerFactory.getLogger(BatchConfiguration.class);
    private static final Duration JOB_TERMINATION_TIMEOUT = Duration.ofSeconds(30);

    @Bean
    @BatchTaskExecutor
    TaskExecutor batchTaskExecutor() {
        var executor = new SimpleAsyncTaskExecutor("batch-");
        executor.setVirtualThreads(true);
        executor.setCancelRemainingTasksOnClose(true);
        executor.setTaskTerminationTimeout(JOB_TERMINATION_TIMEOUT.toMillis());
        return executor;
    }

    @Bean
    InterruptedJobRecovery interruptedJobRecovery(JobRepository jobRepository, JobOperator jobOperator) {
        return new InterruptedJobRecovery(jobRepository, jobOperator);
    }

    static class InterruptedJobRecovery {

        private final JobRepository jobRepository;
        private final JobOperator jobOperator;

        InterruptedJobRecovery(JobRepository jobRepository, JobOperator jobOperator) {
            this.jobRepository = jobRepository;
            this.jobOperator = jobOperator;
        }

        @EventListener(ApplicationReadyEvent.class)
        void markInterruptedExecutionsFailed() {
            for (var jobName : jobRepository.getJobNames()) {
                for (var execution : jobRepository.findRunningJobExecutions(jobName)) {
                    log.warn("Marking job execution {} of {} as failed; it was interrupted by a shutdown",
                            execution.getId(), jobName);
                    jobOperator.recover(execution);
                }
                var lastInstance = jobRepository.getLastJobInstance(jobName);
                var lastExecution = lastInstance == null ? null : jobRepository.getLastJobExecution(lastInstance);
                if (lastExecution != null && lastExecution.getStatus() == BatchStatus.UNKNOWN) {
                    log.warn("Marking job execution {} of {} as failed; a shutdown left it in an unknown state",
                            lastExecution.getId(), jobName);
                    markFailed(lastExecution);
                }
            }
        }

        private void markFailed(JobExecution execution) {
            for (var step : execution.getStepExecutions()) {
                if (step.getStatus().isRunning() || step.getStatus() == BatchStatus.UNKNOWN) {
                    step.setStatus(BatchStatus.FAILED);
                    if (step.getEndTime() == null) {
                        step.setEndTime(LocalDateTime.now());
                    }
                    jobRepository.update(step);
                }
            }
            execution.setStatus(BatchStatus.FAILED);
            if (execution.getEndTime() == null) {
                execution.setEndTime(LocalDateTime.now());
            }
            jobRepository.update(execution);
        }
    }
}
