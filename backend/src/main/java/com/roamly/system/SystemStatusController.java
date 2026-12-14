package com.roamly.system;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the UI which providers are live, demo or off, so it never presents demo data as real. */
@RestController
@RequestMapping("/api/v1/system")
class SystemStatusController {

    private final ProviderProperties providers;

    SystemStatusController(ProviderProperties providers) {
        this.providers = providers;
    }

    @GetMapping("/status")
    SystemStatus status() {
        return new SystemStatus(
                "Roamly",
                Map.of(
                        "places", providers.places(),
                        "routing", providers.routing(),
                        "search", providers.search(),
                        "flights", providers.flights(),
                        "hotels", providers.hotels()));
    }

    record SystemStatus(String application, Map<String, ProviderProperties.Mode> providers) {}
}
