package com.alexkuchar.dogear;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseMigrationApiTest extends ApiTest {

    @Autowired
    private Flyway flyway;

    @Test
    void appliesAllMigrationsOnStartup() {
        var info = flyway.info();

        assertThat(info.applied()).isNotEmpty();
        assertThat(info.pending()).isEmpty();
    }
}
