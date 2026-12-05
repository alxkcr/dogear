package com.alexkuchar.dogear.shared;

import org.springframework.batch.core.repository.JobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin/jobs")
class JobStatusController {

    private final JobRepository jobRepository;

    JobStatusController(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @GetMapping("/{id}")
    JobStatus status(@PathVariable long id) {
        var execution = jobRepository.getJobExecution(id);
        if (execution == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No job execution with this ID.");
        }
        return JobStatus.of(execution);
    }
}
