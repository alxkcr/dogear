package com.alexkuchar.dogear.accounts;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(AdminProperties.class)
class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AdminProperties admin;
    private final UserRepository users;
    private final Registration registration;

    AdminBootstrap(AdminProperties admin, UserRepository users, Registration registration) {
        this.admin = admin;
        this.users = users;
        this.registration = registration;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!admin.isConfigured()) {
            log.warn("No admin exists and dogear.admin.email is not set; skipping admin bootstrap");
            return;
        }
        PasswordPolicy.violation(admin.password(), admin.email()).ifPresent(reason -> {
            throw new IllegalStateException("dogear.admin.password " + reason);
        });
        if (users.existsByEmail(Registration.normalize(admin.email()))) {
            throw new IllegalStateException("dogear.admin.email belongs to an existing non-admin account; refusing to promote it");
        }
        registration.register(admin.email(), admin.password(), admin.displayName(), Role.ADMIN);
        log.info("Bootstrapped the first admin from configuration");
    }
}
