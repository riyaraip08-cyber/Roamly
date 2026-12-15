package com.roamly.places.internal;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Reads OpenStreetMap through Overpass. Only a complete answer is returned. */
@Component
class OverpassClient {

    private static final Logger LOG = LoggerFactory.getLogger(OverpassClient.class);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(150);

    private final DiscoveryProperties properties;
    private final JsonMapper json;
    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();

    OverpassClient(DiscoveryProperties properties, JsonMapper json) {
        this.properties = properties;
        this.json = json;
    }

    List<Element> query(String query) throws InterruptedException {
        String lastProblem = "no server is configured";
        for (int round = 0; round < properties.rounds(); round++) {
            for (URI url : properties.overpassUrls()) {
                try {
                    return ask(url, query);
                } catch (IOException | JacksonException exception) {
                    lastProblem = url.getHost() + ": " + exception.getMessage();
                    LOG.warn("Overpass request failed, {}", lastProblem);
                    Thread.sleep(properties.retryDelay());
                }
            }
        }
        throw new IllegalStateException("Map data is unavailable. " + lastProblem);
    }

    private List<Element> ask(URI url, String query) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(url)
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", properties.userAgent())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("data=" + URLEncoder.encode(query, StandardCharsets.UTF_8)))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("status " + response.statusCode());
        }
        Answer answer = json.readValue(response.body(), Answer.class);
        // A timed-out query still answers 200, with a remark and only part of the data.
        if (answer.elements() == null || answer.remark() != null) {
            throw new IOException("incomplete answer: " + answer.remark());
        }
        return answer.elements();
    }

    record Answer(String remark, List<Element> elements) {}

    /** A node has its own position; ways and relations carry a centre. */
    record Element(String type, long id, Double lat, Double lon, Center center, Map<String, String> tags) {}

    record Center(Double lat, Double lon) {}
}
