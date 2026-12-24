package com.roamly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = "roamly.security.registrations-per-hour=100")
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class AccountsAndTripsTest {

    private static final String PASSWORD = "correct-horse-battery";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void registrationSignsInAndStoresOnlyAHash() throws Exception {
        String email = newEmail();
        Cookie session = register(email);

        mvc.perform(get("/api/v1/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("TRAVELER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        String stored = jdbc.sql("select password_hash from users where email = ?")
                .param(email)
                .query(String.class)
                .single();
        assertThat(stored).startsWith("{bcrypt}").doesNotContain(PASSWORD);
    }

    @Test
    void duplicateEmailsAreRefusedWhateverTheCase() throws Exception {
        String email = newEmail();
        register(email);

        mvc.perform(json(post("/api/v1/auth/register"), registration(email.toUpperCase())))
                .andExpect(status().isConflict());
    }

    @Test
    void writesWithoutACsrfTokenAreRefused() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration(newEmail())))
                .andExpect(status().isForbidden());
    }

    @Test
    void repeatedWrongPasswordsAreBlocked() throws Exception {
        String email = newEmail();
        register(email);
        String wrong = "{\"email\":\"%s\",\"password\":\"not-the-password\"}".formatted(email);

        for (int attempt = 0; attempt < 5; attempt++) {
            mvc.perform(json(post("/api/v1/auth/login"), wrong)).andExpect(status().isUnauthorized());
        }
        mvc.perform(json(post("/api/v1/auth/login"), wrong)).andExpect(status().isTooManyRequests());
    }

    @Test
    void changingTheClientAddressDoesNotBypassTheAccountLimit() throws Exception {
        String email = newEmail();
        register(email);
        String wrong = "{\"email\":\"%s\",\"password\":\"not-the-password\"}".formatted(email);

        for (int attempt = 0; attempt < 20; attempt++) {
            mvc.perform(json(post("/api/v1/auth/login"), wrong).with(from("203.0.113." + attempt)))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(json(post("/api/v1/auth/login"), wrong).with(from("198.51.100.1")))
                .andExpect(status().isTooManyRequests());
    }

    private static RequestPostProcessor from(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    @Test
    void signingOutEndsTheSession() throws Exception {
        Cookie session = register(newEmail());

        mvc.perform(post("/api/v1/auth/logout").cookie(session).with(csrf())).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/me").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void ownerCanManageATripAndSeesComputedTotals() throws Exception {
        Cookie session = register(newEmail());
        String id = createTrip(session);

        mvc.perform(get("/api/v1/trips/" + id).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nights").value(5))
                .andExpect(jsonPath("$.budgetTotal").value("100000.00"));
        mvc.perform(json(put("/api/v1/trips/" + id), trip("goa", 0)).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destinationSlug").value("goa"))
                .andExpect(jsonPath("$.version").value(1));
        // The second edit was made against the old version.
        mvc.perform(json(put("/api/v1/trips/" + id), trip("goa", 0)).cookie(session))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/trips/" + id).cookie(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/trips").cookie(session)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void anotherUsersTripLooksMissing() throws Exception {
        Cookie owner = register(newEmail());
        String id = createTrip(owner);
        Cookie other = register(newEmail());

        mvc.perform(get("/api/v1/trips/" + id).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(json(put("/api/v1/trips/" + id), trip("goa", 0)).cookie(other))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/trips/" + id).cookie(other).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/trips").cookie(other)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/v1/trips/" + id).cookie(owner)).andExpect(status().isOk());
    }

    @Test
    void invalidTripsAreRefused() throws Exception {
        Cookie session = register(newEmail());

        mvc.perform(json(post("/api/v1/trips"), trip("atlantis", 0)).cookie(session))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/v1/trips"), trip("goa", 0).replace("2027-01-15", "2027-01-01"))
                        .cookie(session))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/v1/trips"), "{}").cookie(session)).andExpect(status().isBadRequest());
    }

    @Test
    void deletingAnAccountRemovesItsTripsAndSessions() throws Exception {
        String email = newEmail();
        Cookie session = register(email);
        String id = createTrip(session);

        mvc.perform(json(delete("/api/v1/me"), "{\"password\":\"wrong-password\"}")
                        .cookie(session))
                .andExpect(status().isBadRequest());
        mvc.perform(json(delete("/api/v1/me"), "{\"password\":\"%s\"}".formatted(PASSWORD))
                        .cookie(session))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/me").cookie(session)).andExpect(status().isUnauthorized());
        assertThat(jdbc.sql("select count(*) from trips where id = ?::uuid")
                        .param(id)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void expensesAreTotalledAgainstTheBudget() throws Exception {
        Cookie session = register(newEmail());
        String path = "/api/v1/trips/" + createTrip(session);

        mvc.perform(json(post(path + "/expenses"), expense("FOOD", "150.50")).cookie(session))
                .andExpect(status().isCreated());
        String body = mvc.perform(
                        json(post(path + "/expenses"), expense("STAY", "2000")).cookie(session))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.spent").value("2150.50"))
                .andExpect(jsonPath("$.remaining").value("97849.50"))
                .andExpect(jsonPath("$.categories", hasSize(2)))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(body, "$.expenses[0].id");
        String one = path + "/expenses/" + id;
        String before = mvc.perform(get(path + "/budget").cookie(session))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String category = JsonPath.read(before, "$.expenses[0].category");
        String amount = JsonPath.read(before, "$.expenses[0].amount");
        mvc.perform(json(put(one), expense(category, "300")).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expenses", hasSize(2)))
                .andExpect(jsonPath("$.expenses[?(@.id=='" + id + "')].amount").value("300.00"));
        mvc.perform(json(put(one), expense(category, "-5")).cookie(session)).andExpect(status().isBadRequest());
        mvc.perform(json(put(one), expense(category, amount)).cookie(session))
                .andExpect(jsonPath("$.spent").value("2150.50"));
        mvc.perform(delete(path + "/expenses/" + id).cookie(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expenses", hasSize(1)));
        mvc.perform(json(post(path + "/expenses"), expense("FOOD", "-5")).cookie(session))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anotherUsersExpensesAreOutOfReach() throws Exception {
        Cookie owner = register(newEmail());
        String path = "/api/v1/trips/" + createTrip(owner);
        String body = mvc.perform(
                        json(post(path + "/expenses"), expense("FOOD", "10")).cookie(owner))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(body, "$.expenses[0].id");
        Cookie other = register(newEmail());
        String othersTrip = "/api/v1/trips/" + createTrip(other);

        mvc.perform(get(path + "/budget").cookie(other)).andExpect(status().isNotFound());
        mvc.perform(json(post(path + "/expenses"), expense("FOOD", "10")).cookie(other))
                .andExpect(status().isNotFound());
        mvc.perform(delete(path + "/expenses/" + id).cookie(other).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(json(put(path + "/expenses/" + id), expense("FOOD", "99")).cookie(other))
                .andExpect(status().isNotFound());
        mvc.perform(json(put(othersTrip + "/expenses/" + id), expense("FOOD", "99"))
                        .cookie(other))
                .andExpect(status().isNotFound());
        // Nor through a trip of their own.
        mvc.perform(delete(othersTrip + "/expenses/" + id).cookie(other).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(get(path + "/budget").cookie(owner)).andExpect(jsonPath("$.expenses", hasSize(1)));
    }

    private static String expense(String category, String amount) {
        return "{\"category\":\"%s\",\"label\":\"Lunch\",\"amount\":%s,\"spentOn\":\"2027-01-11\"}"
                .formatted(category, amount);
    }

    @Test
    void dayPlansAreOrderedAndPrivate() throws Exception {
        Cookie owner = register(newEmail());
        String path = "/api/v1/trips/" + createTrip(owner) + "/activities";

        mvc.perform(json(post(path), plan(2, null, "Living root bridge")).cookie(owner))
                .andExpect(status().isCreated());
        mvc.perform(json(post(path), plan(1, "09:30", "Arrive in Shillong")).cookie(owner))
                .andExpect(jsonPath("$[0].title").value("Arrive in Shillong"))
                .andExpect(jsonPath("$[0].startTime").value("09:30"))
                .andExpect(jsonPath("$[1].dayNumber").value(2));
        // The trip has six days.
        mvc.perform(json(post(path), plan(7, null, "Too late")).cookie(owner)).andExpect(status().isBadRequest());

        Cookie other = register(newEmail());
        mvc.perform(get(path).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(json(post(path), plan(1, null, "Intrusion")).cookie(other)).andExpect(status().isNotFound());
    }

    private static String plan(int day, String time, String title) {
        return "{\"dayNumber\":%d,\"startTime\":%s,\"category\":\"ACTIVITIES\",\"title\":\"%s\"}"
                .formatted(day, time == null ? "null" : "\"" + time + "\"", title);
    }

    @Test
    void destinationsArePublicAndCarryTheirSource() throws Exception {
        mvc.perform(get("/api/v1/destinations")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(15)));
        mvc.perform(get("/api/v1/destinations/meghalaya"))
                .andExpect(jsonPath("$.destination.source.licence").value("CC BY-SA 4.0"))
                .andExpect(jsonPath("$.bases", hasSize(3)))
                // No article was found for Dawki, so nothing is made up for it.
                .andExpect(jsonPath("$.bases[1].slug").value("dawki"))
                .andExpect(jsonPath("$.bases[1].summary").isEmpty());
        mvc.perform(get("/api/v1/destinations/atlantis")).andExpect(status().isNotFound());
    }

    private Cookie register(String email) throws Exception {
        var response = mvc.perform(json(post("/api/v1/auth/register"), registration(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse();
        return response.getCookie("SESSION");
    }

    private String createTrip(Cookie session) throws Exception {
        String body = mvc.perform(
                        json(post("/api/v1/trips"), trip("meghalaya", 0)).cookie(session))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String newEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private static String registration(String email) {
        return "{\"email\":\"%s\",\"password\":\"%s\",\"displayName\":\"Asha\"}".formatted(email, PASSWORD);
    }

    private static String trip(String destination, int version) {
        return """
                {"title":"Hills","origin":"Bangalore","destinationSlug":"%s","startDate":"2027-01-10",
                 "endDate":"2027-01-15","travelerCount":4,"budgetAmount":25000,"budgetScope":"PER_PERSON",
                 "interests":["nature","waterfalls"],"notes":"We do not drive.","version":%d}
                """.formatted(destination, version);
    }
}
