package com.roamly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Runs against the places shipped in the migrations. */
@SpringBootTest(properties = "roamly.security.registrations-per-hour=100")
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class ItineraryTest {

    private static final String SETTINGS =
            "{\"pace\":\"BALANCED\",\"transport\":\"TAXI\",\"stayType\":\"HOTEL\",\"stayRate\":1000,"
                    + "\"foodRate\":500,\"transportRate\":800}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void everyListedDestinationHasEnoughPlacesToPlan() {
        var thin = jdbc.sql("""
                        select d.slug from destinations d
                        where d.parent_slug is null and
                              (select count(*) from places p join destinations x on x.slug = p.destination_slug
                               where p.kind = 'SIGHT' and (x.slug = d.slug or x.parent_slug = d.slug)) < 8
                        """).query(String.class).list();
        assertThat(thin).isEmpty();
    }

    @Test
    void generatesEveryDayWithCostsFromTheTravellersRates() throws Exception {
        Cookie user = register();
        String path = trip(user, "goa", "2027-01-10", "2027-01-12");

        String body = send(post(path + "/generate"), SETTINGS, user);

        assertThat(JsonPath.<List<Integer>>read(body, "$.days[*].dayNumber")).containsExactly(1, 2, 3);
        for (int day = 0; day < 3; day++) {
            String at = "$.days[" + day + "].stops[?(@.category=='ACTIVITIES')].place.id";
            assertThat(JsonPath.<List<String>>read(body, at)).isNotEmpty();
        }
        assertThat(JsonPath.<List<String>>read(body, "$.days[*].stops[?(@.category=='ACTIVITIES')].place.id"))
                .doesNotHaveDuplicates();
        assertThat(JsonPath.<List<Double>>read(body, "$.days[*].stops[*].legKm"))
                .isNotEmpty();
        // Two people: food 1,000 a day, transport 800 a day, stay 2,000 for each of two nights; fees are extra.
        assertThat(Double.parseDouble(JsonPath.read(body, "$.totals.known"))).isGreaterThanOrEqualTo(9400);
        assertThat(JsonPath.<String>read(body, "$.attribution")).contains("OpenStreetMap");
        // The choices are remembered.
        String again =
                mvc.perform(get(path).cookie(user)).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<String>read(again, "$.settings.transport")).isEqualTo("TAXI");
    }

    @Test
    void regeneratingOneDayLeavesTheOthersAndTheUsersEdits() throws Exception {
        Cookie user = register();
        String path = trip(user, "goa", "2027-01-10", "2027-01-12");
        String first = send(post(path + "/generate"), SETTINGS, user);
        String editedId =
                JsonPath.<List<String>>read(first, "$.days[1].stops[*].id").getFirst();
        send(put(path + "/entries/" + editedId), "{\"title\":\"My own start\",\"startTime\":\"08:00\"}", user);

        String after = send(post(path + "/days/2/regenerate"), "", user);

        assertThat(ids(after, 0)).isEqualTo(ids(first, 0));
        assertThat(ids(after, 2)).isEqualTo(ids(first, 2));
        assertThat(ids(after, 1)).isNotEqualTo(ids(first, 1)).contains(editedId);
        assertThat(JsonPath.<List<String>>read(after, "$.days[1].stops[*].title"))
                .contains("My own start");
    }

    @Test
    void aStopCanBeReplacedWithANearbyAlternative() throws Exception {
        Cookie user = register();
        String path = trip(user, "goa", "2027-01-10", "2027-01-11");
        String plan = send(post(path + "/generate"), SETTINGS, user);
        String entry = JsonPath.<List<String>>read(plan, "$.days[0].stops[?(@.category=='ACTIVITIES')].id")
                .getFirst();
        String options = mvc.perform(
                        get(path + "/entries/" + entry + "/alternatives").cookie(user))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String placeId = JsonPath.read(options, "$[0].id");

        String after =
                send(put(path + "/entries/" + entry), "{\"title\":\"x\",\"placeId\":\"%s\"}".formatted(placeId), user);

        assertThat(JsonPath.<List<String>>read(after, "$.days[0].stops[?(@.id=='%s')].place.id".formatted(entry)))
                .containsExactly(placeId);
    }

    @Test
    void replacingAMealKeepsItAMealAndStaysNearby() throws Exception {
        Cookie user = register();
        String path = trip(user, "goa", "2027-01-10", "2027-01-11");
        String plan = send(post(path + "/generate"), SETTINGS, user);
        String dinner = JsonPath.<List<String>>read(plan, "$.days[0].stops[?(@.title =~ /Dinner.*/)].id")
                .getFirst();
        String options = mvc.perform(
                        get(path + "/entries/" + dinner + "/alternatives").cookie(user))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String after = send(
                put(path + "/entries/" + dinner),
                "{\"title\":\"x\",\"placeId\":\"%s\"}".formatted(JsonPath.<String>read(options, "$[0].id")),
                user);

        assertThat(JsonPath.<List<String>>read(after, "$.days[0].stops[?(@.id=='%s')].title".formatted(dinner)))
                .allMatch(title -> title.startsWith("Dinner at "));
    }

    @Test
    void refusesTripsWithoutDatesAndOtherPeoplesTrips() throws Exception {
        Cookie owner = register();
        String undated = trip(owner, "goa", null, null);
        mvc.perform(json(post(undated + "/generate"), SETTINGS).cookie(owner)).andExpect(status().isBadRequest());

        String path = trip(owner, "goa", "2027-01-10", "2027-01-11");
        Cookie other = register();
        mvc.perform(get(path).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(json(post(path + "/generate"), SETTINGS).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(json(post(path + "/days/1/regenerate"), "").cookie(other)).andExpect(status().isNotFound());
        mvc.perform(json(post(path + "/generate"), "{}").cookie(owner)).andExpect(status().isBadRequest());
    }

    private static List<String> ids(String body, int day) {
        return JsonPath.read(body, "$.days[" + day + "].stops[*].id");
    }

    private String send(MockHttpServletRequestBuilder request, String body, Cookie user) throws Exception {
        return mvc.perform(json(request, body).cookie(user))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private Cookie register() throws Exception {
        String body = "{\"email\":\"user-%s@example.com\",\"password\":\"correct-horse-battery\",\"displayName\":\"A\"}"
                .formatted(UUID.randomUUID());
        return mvc.perform(json(post("/api/v1/auth/register"), body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getCookie("SESSION");
    }

    /** Returns the itinerary path of a new two-person trip. */
    private String trip(Cookie user, String destination, String start, String end) throws Exception {
        String dates = start == null ? "" : ",\"startDate\":\"%s\",\"endDate\":\"%s\"".formatted(start, end);
        String body = "{\"title\":\"T\",\"origin\":\"Pune\",\"destinationSlug\":\"%s\",\"travelerCount\":2%s}"
                .formatted(destination, dates);
        String created = mvc.perform(json(post("/api/v1/trips"), body).cookie(user))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return "/api/v1/trips/" + JsonPath.read(created, "$.id") + "/itinerary";
    }
}
