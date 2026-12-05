package com.alexkuchar.dogear.catalog.importing;

import com.alexkuchar.dogear.shared.JobStatus;
import java.net.URI;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CatalogImportController {

    private final CatalogImportLauncher launcher;

    CatalogImportController(CatalogImportLauncher launcher) {
        this.launcher = launcher;
    }

    @PostMapping("/api/v1/admin/catalog-import")
    ResponseEntity<JobStatus> start() throws JobRestartException {
        var execution = launcher.start();
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/admin/jobs/" + execution.getId()))
                .body(JobStatus.of(execution));
    }
}
