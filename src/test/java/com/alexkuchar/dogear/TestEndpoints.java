package com.alexkuchar.dogear;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@TestConfiguration(proxyBeanMethods = false)
@RestController
class TestEndpoints {

    @GetMapping("/test/failing")
    String fail() {
        throw new IllegalStateException("secret internal detail");
    }

    @GetMapping("/test/thread")
    String isVirtual() {
        return String.valueOf(Thread.currentThread().isVirtual());
    }
}
