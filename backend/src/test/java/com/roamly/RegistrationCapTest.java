package com.roamly;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "roamly.security.registrations-per-hour-overall=2")
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class RegistrationCapTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void newAccountsAreCappedAcrossAllAddresses() throws Exception {
        for (int attempt = 0; attempt < 3; attempt++) {
            String address = "203.0.113." + attempt;
            String body = "{\"email\":\"%s@example.com\",\"password\":\"correct-horse-battery\",\"displayName\":\"T\"}"
                    .formatted(UUID.randomUUID());
            mvc.perform(post("/api/v1/auth/register")
                            .with(csrf())
                            .with(request -> {
                                request.setRemoteAddr(address);
                                return request;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(attempt < 2 ? status().isCreated() : status().isTooManyRequests());
        }
    }
}
