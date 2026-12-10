package com.alexkuchar.dogear;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import static org.assertj.core.api.Assertions.assertThat;

class ModuleStructureTest {

    private final ApplicationModules modules = ApplicationModules.of(DogearApplication.class);

    @Test
    void hasTheAgreedModules() {
        assertThat(modules.stream().map(ApplicationModule::getIdentifier).map(Object::toString))
                .containsExactlyInAnyOrder(
                        "catalog", "search", "covers", "accounts",
                        "tracking", "reviews", "recommendations", "shared");
    }

    @Test
    void respectsModuleBoundaries() {
        modules.verify();
    }
}
