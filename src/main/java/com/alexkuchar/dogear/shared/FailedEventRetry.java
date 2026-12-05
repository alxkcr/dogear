package com.alexkuchar.dogear.shared;

import org.springframework.context.annotation.Configuration;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class FailedEventRetry {

    private final IncompleteEventPublications publications;

    FailedEventRetry(IncompleteEventPublications publications) {
        this.publications = publications;
    }

    @Scheduled(fixedDelayString = "${dogear.events.retry-interval}", initialDelayString = "${dogear.events.retry-interval}")
    void resubmitFailedPublications() {
        publications.resubmitIncompletePublications(ResubmissionOptions.defaults());
    }
}
