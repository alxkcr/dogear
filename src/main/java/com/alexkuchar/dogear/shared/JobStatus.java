package com.alexkuchar.dogear.shared;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.step.StepExecution;

public record JobStatus(
        long id,
        String job,
        String status,
        String exitCode,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        List<StepStatus> steps) {

    public static JobStatus of(JobExecution execution) {
        var steps = execution.getStepExecutions().stream()
                .sorted(Comparator.comparing(StepExecution::getId))
                .map(StepStatus::of)
                .toList();
        return new JobStatus(
                execution.getId(),
                execution.getJobInstance().getJobName(),
                execution.getStatus().name(),
                execution.getExitStatus().getExitCode(),
                execution.getCreateTime(),
                execution.getStartTime(),
                execution.getEndTime(),
                steps);
    }

    public record StepStatus(
            String name,
            String status,
            long readCount,
            long writeCount,
            long filterCount,
            long skipCount,
            long commitCount) {

        static StepStatus of(StepExecution step) {
            return new StepStatus(
                    step.getStepName(),
                    step.getStatus().name(),
                    step.getReadCount(),
                    step.getWriteCount(),
                    step.getFilterCount(),
                    step.getSkipCount(),
                    step.getCommitCount());
        }
    }
}
