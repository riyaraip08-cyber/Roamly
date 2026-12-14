package com.roamly;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {

    @Test
    void moduleBoundariesAreRespected() {
        var modules = ApplicationModules.of(RoamlyApplication.class);
        assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
                .containsExactlyInAnyOrder(
                        "identity",
                        "trip",
                        "places",
                        "travel",
                        "safety",
                        "budget",
                        "knowledge",
                        "ai",
                        "planning",
                        "providers",
                        "admin",
                        "system",
                        "shared");
        modules.verify();
    }
}
