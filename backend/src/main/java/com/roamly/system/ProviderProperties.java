package com.roamly.system;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configured mode of each external provider. An invalid value stops the application at startup. */
@ConfigurationProperties("roamly.providers")
record ProviderProperties(Mode places, Mode routing, Mode search, Mode flights, Mode hotels) {

    enum Mode {
        LIVE,
        DEMO,
        OFF
    }
}
