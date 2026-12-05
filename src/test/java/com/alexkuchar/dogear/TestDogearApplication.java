package com.alexkuchar.dogear;

import org.springframework.boot.SpringApplication;

public class TestDogearApplication {

    static void main(String[] args) {
        SpringApplication.from(DogearApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
