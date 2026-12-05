package com.alexkuchar.dogear;

import com.alexkuchar.dogear.catalog.OpenLibraryDumpServer;
import org.springframework.boot.SpringApplication;

public class TestDogearApplication {

    static void main(String[] args) {
        SpringApplication.from(DogearApplication::main)
                .with(TestcontainersConfiguration.class, OpenLibraryDumpServer.class)
                .run(args);
    }
}
