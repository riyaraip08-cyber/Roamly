package com.roamly.shared.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class ApiErrorHandlingTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
            .setControllerAdvice(new ApiExceptionHandler())
            .addFilters(new RequestIdFilter())
            .build();

    @Test
    void unexpectedErrorHidesInternalDetails() throws Exception {
        mvc.perform(get("/api/boom").header(RequestIdFilter.HEADER, "abc12345"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.requestId").value("abc12345"))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void invalidInputListsTheFields() throws Exception {
        mvc.perform(post("/api/echo").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void unsafeRequestIdIsReplaced() throws Exception {
        mvc.perform(get("/api/boom").header(RequestIdFilter.HEADER, "bad id\nforged log line"))
                .andExpect(header().string(RequestIdFilter.HEADER, not(containsString("forged"))));
    }

    @RestController
    static class FailingController {

        @GetMapping("/api/boom")
        String boom() {
            throw new IllegalStateException("secret internal detail");
        }

        @PostMapping("/api/echo")
        String echo(@Valid @RequestBody Input input) {
            return input.name();
        }
    }

    record Input(@NotBlank String name) {}
}
