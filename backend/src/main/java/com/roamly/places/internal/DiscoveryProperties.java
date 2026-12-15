package com.roamly.places.internal;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * How place data is fetched. The defaults suit the free public Overpass servers: one request at a time, with pauses.
 *
 * @param rounds how many times each server is tried before a fetch fails
 */
@ConfigurationProperties("roamly.discovery")
record DiscoveryProperties(
        List<URI> overpassUrls,
        String userAgent,
        int rounds,
        Duration retryDelay,
        Duration pause,
        Duration refreshAfter,
        Duration retryFailedAfter) {}
