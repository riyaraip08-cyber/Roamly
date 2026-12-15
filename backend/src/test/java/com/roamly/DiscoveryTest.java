package com.roamly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Discovery against a local stand-in for Overpass, so no test depends on a public server. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class DiscoveryTest {

    private static final AtomicInteger MANANTHAVADY_QUERIES = new AtomicInteger();
    private static final AtomicInteger VYTHIRI_QUERIES = new AtomicInteger();
    private static final HttpServer OVERPASS = standIn();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @DynamicPropertySource
    static void overpass(DynamicPropertyRegistry registry) {
        registry.add(
                "roamly.discovery.overpass-urls",
                () -> "http://127.0.0.1:" + OVERPASS.getAddress().getPort());
        registry.add("roamly.discovery.rounds", () -> 1);
        registry.add("roamly.discovery.retry-delay", () -> "1ms");
        registry.add("roamly.discovery.pause", () -> "1ms");
    }

    @AfterAll
    static void stop() {
        OVERPASS.stop(0);
    }

    @Test
    void findsPlacesAcrossEveryRegionWithoutChangingTripPlanningData() throws Exception {
        String planned = "select count(*) from places where destination_slug = 'goa'";
        long before = jdbc.sql(planned).query(Long.class).single();

        String area = exploreUntilSettled("goa");

        assertThat(JsonPath.<String>read(area, "$.status")).isEqualTo("READY");
        assertThat(JsonPath.<List<String>>read(area, "$.regions[*].name"))
                .containsExactly("Kushavati", "North Goa", "South Goa", "Elsewhere in Goa");
        String places = "/api/v1/areas/" + JsonPath.read(area, "$.id") + "/places";
        String all = body(places);
        assertThat(JsonPath.<List<String>>read(all, "$.items[*].name"))
                .contains("Palolem Beach", "Agonda Beach", "Dudhsagar Falls", "Test Cafe", "Gap Viewpoint")
                // Unnamed for a visitor, private, or not somewhere to visit.
                .doesNotContain("Police Station", "Private Cove");
        assertThat(JsonPath.<Integer>read(all, "$.total")).isEqualTo(5);
        assertThat(JsonPath.<List<String>>read(all, "$.items[?(@.name=='Palolem Beach')].sourceUrl"))
                .containsExactly("https://www.openstreetmap.org/relation/8111859");
        assertThat(JsonPath.<List<Object>>read(all, "$.items[?(@.name=='Test Cafe')].website"))
                .containsExactly((Object) null);

        String kushavati = JsonPath.<List<String>>read(area, "$.regions[?(@.name=='Kushavati')].id")
                .getFirst();
        String beaches = body(places + "?category=BEACH&region=" + kushavati);
        assertThat(JsonPath.<List<String>>read(beaches, "$.items[*].name"))
                .containsExactlyInAnyOrder("Palolem Beach", "Agonda Beach");
        assertThat(jdbc.sql(planned).query(Long.class).single()).isEqualTo(before);
    }

    @Test
    void anAreaWithoutSubRegionsIsItsOwnRegion() throws Exception {
        String area = exploreUntilSettled("coorg");

        assertThat(JsonPath.<String>read(area, "$.status")).isEqualTo("READY");
        assertThat(JsonPath.<List<String>>read(area, "$.regions[*].name")).containsExactly("Coorg");
    }

    @Test
    void aRetryContinuesWithTheRegionsStillMissing() throws Exception {
        String first = exploreUntilSettled("wayanad");
        assertThat(JsonPath.<String>read(first, "$.status")).isEqualTo("FAILED");
        assertThat(JsonPath.<List<String>>read(first, "$.regions[*].name")).containsExactly("Mananthavady");

        jdbc.sql("update areas set failed_at = failed_at - interval '1 hour'").update();
        String second = exploreUntilSettled("wayanad");

        assertThat(JsonPath.<String>read(second, "$.status")).isEqualTo("READY");
        assertThat(JsonPath.<List<String>>read(second, "$.regions[*].name")).containsExactly("Mananthavady", "Vythiri");
        assertThat(MANANTHAVADY_QUERIES).hasValue(1);
    }

    @Test
    void anIncompleteAnswerIsAFailureNotAShortList() throws Exception {
        String area = exploreUntilSettled("meghalaya");

        assertThat(JsonPath.<String>read(area, "$.status")).isEqualTo("FAILED");
        assertThat(JsonPath.<List<Object>>read(area, "$.regions")).isEmpty();
    }

    @Test
    void onlyListedDestinationsCanBeExploredAndOnlyWithTheCsrfToken() throws Exception {
        mvc.perform(post("/api/v1/areas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destination\":\"jaipur\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/areas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destination\":\"goa\"}"))
                .andExpect(status().isForbidden());
    }

    private String exploreUntilSettled(String destination) throws Exception {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(20));
        while (true) {
            String area = mvc.perform(post("/api/v1/areas")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"destination\":\"" + destination + "\"}"))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            String state = JsonPath.read(area, "$.status");
            if (state.equals("READY") || state.equals("FAILED")) {
                return area;
            }
            assertThat(Instant.now()).isBefore(deadline);
            Thread.sleep(50);
        }
    }

    private String body(String path) throws Exception {
        return mvc.perform(get(path))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private static HttpServer standIn() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String query = URLDecoder.decode(
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
                        StandardCharsets.UTF_8);
                byte[] answer = answer(query).getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, answer.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(answer);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String answer(String query) {
        // Boundaries: Goa has districts, Coorg has nothing below it, Meghalaya's query times out.
        if (query.contains("rel(11251493);")) {
            return elements(
                    boundary(11251493, "4", "Goa"),
                    boundary(1997193, "5", "North Goa"),
                    boundary(1997194, "5", "South Goa"),
                    boundary(20712447, "5", "Kushavati"),
                    boundary(10090772, "6", "Canacona"));
        }
        if (query.contains("rel(2020511);")) {
            return elements(boundary(2020511, "5", "Coorg"));
        }
        if (query.contains("rel(2027521);")) {
            return "{\"remark\":\"runtime error: Query timed out\",\"elements\":[]}";
        }
        if (query.contains("rel(2018203);")) {
            return elements(
                    boundary(2018203, "5", "Wayanad"), boundary(11, "6", "Mananthavady"), boundary(12, "6", "Vythiri"));
        }
        // What no sub-region covers.
        if (query.contains("- .in")) {
            return query.contains("area(3611251493)") ? elements("""
                            {"type":"node","id":4,"lat":15.4,"lon":74.1,
                             "tags":{"name":"Gap Viewpoint","tourism":"viewpoint"}}""") : elements();
        }
        if (query.contains("area(3600000011)")) {
            MANANTHAVADY_QUERIES.incrementAndGet();
            return elements();
        }
        // Fails the first time only.
        if (query.contains("area(3600000012)") && VYTHIRI_QUERIES.getAndIncrement() == 0) {
            return "{\"remark\":\"runtime error: Query timed out\",\"elements\":[]}";
        }
        // Places, by the area number of each region.
        if (query.contains("area(3620712447)")) {
            return elements("""
                    {"type":"relation","id":8111859,"center":{"lat":15.0086661,"lon":74.0203046},
                     "tags":{"name":"Palolem Beach","natural":"beach"}}""", """
                    {"type":"way","id":128594641,"center":{"lat":15.0425829,"lon":73.9852374},
                     "tags":{"name":"Agonda Beach","natural":"beach"}}""", """
                    {"type":"node","id":1,"lat":15.01,"lon":74.02,
                     "tags":{"name":"Private Cove","natural":"beach","access":"private"}}""");
        }
        if (query.contains("area(3601997194)")) {
            return elements("""
                    {"type":"node","id":1241285499,"lat":15.3156176,"lon":74.3142493,
                     "tags":{"name":"Dudhsagar Falls","waterway":"waterfall"}}""", """
                    {"type":"node","id":2,"lat":15.3,"lon":74.0,
                     "tags":{"name":"Police Station","historic":"yes"}}""");
        }
        if (query.contains("area(3601997193)")) {
            return elements("""
                    {"type":"node","id":3,"lat":15.5,"lon":73.8,
                     "tags":{"name":"Test Cafe","amenity":"cafe","cuisine":"coffee_shop",
                             "website":"javascript:alert(1)"}}""");
        }
        return elements();
    }

    private static String boundary(long id, String level, String name) {
        return "{\"type\":\"relation\",\"id\":%d,\"tags\":{\"admin_level\":\"%s\",\"name\":\"%s\"}}"
                .formatted(id, level, name);
    }

    private static String elements(String... items) {
        return "{\"elements\":[" + String.join(",", items) + "]}";
    }
}
