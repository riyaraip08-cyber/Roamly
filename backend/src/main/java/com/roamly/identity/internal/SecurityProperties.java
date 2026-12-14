package com.roamly.identity.internal;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("roamly.security")
record SecurityProperties(
        @DefaultValue("5") int signInAttempts,
        @DefaultValue("5") int registrationsPerHour,
        @DefaultValue("20") int signInAttemptsPerAccount,
        @DefaultValue("100") int registrationsPerHourOverall,
        @DefaultValue("7d") Duration absoluteSessionTimeout) {}
