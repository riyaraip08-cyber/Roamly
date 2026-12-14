package com.roamly.compat;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Records what Spring AI sends to the Messages API, using a local fake server (no key, no cost). Current Claude models
 * reject sampling parameters, forced tool choice and disabled thinking. This does not prove that the real API accepts
 * the request.
 */
class ClaudeRequestShapeTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final List<JsonNode> requests = new ArrayList<>();
    private final Queue<String> responses = new ArrayDeque<>();
    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(json.readTree(exchange.getRequestBody().readAllBytes()));
            byte[] body = responses.remove().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"claude-sonnet-5-5", "claude-haiku-5-5"})
    void toolLoopSendsAcceptableRequests(String model) {
        responses.add(message("tool_use", """
                {"type":"tool_use","id":"toolu_1","name":"placeLookup","input":{"name":"Shillong"}}"""));
        responses.add(message("end_turn", """
                {"type":"text","text":"done"}"""));
        var tool = new PlaceTool();

        String answer =
                client(model).prompt().user("Find Shillong").tools(tool).call().content();

        assertThat(answer).isEqualTo("done");
        assertThat(tool.lookups).containsExactly("Shillong");
        assertThat(requests).hasSize(2);
        requests.forEach(request -> assertAcceptable(request, model));
        assertThat(requests.get(1).toString()).contains("tool_result", "toolu_1");
    }

    @Test
    void providerStructuredOutputSendsJsonSchema() {
        responses.add(message("end_turn", """
                {"type":"text","text":"{\\"destination\\":\\"Meghalaya\\",\\"days\\":6}"}"""));

        TripRequest result = client("claude-sonnet-5-5")
                .prompt()
                .user("6 days in Meghalaya")
                .call()
                .entity(TripRequest.class, spec -> spec.useProviderStructuredOutput());

        assertThat(result).isEqualTo(new TripRequest("Meghalaya", 6));
        assertAcceptable(requests.getFirst(), "claude-sonnet-5-5");
        assertThat(requests.getFirst()
                        .path("output_config")
                        .path("format")
                        .path("type")
                        .asString())
                .isEqualTo("json_schema");
    }

    private void assertAcceptable(JsonNode request, String model) {
        assertThat(request.path("model").asString()).isEqualTo(model);
        assertThat(request.has("temperature")).isFalse();
        assertThat(request.has("top_p")).isFalse();
        assertThat(request.has("top_k")).isFalse();
        assertThat(request.path("tool_choice").path("type").asString("auto")).isEqualTo("auto");
        assertThat(request.path("thinking").path("type").asString("adaptive")).isEqualTo("adaptive");
    }

    private ChatClient client(String model) {
        var options = AnthropicChatOptions.builder()
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .apiKey("test-key-not-real")
                .model(model)
                .maxTokens(1024)
                .maxRetries(0)
                .build();
        return ChatClient.create(AnthropicChatModel.builder().options(options).build());
    }

    private static String message(String stopReason, String contentBlock) {
        return """
                {"id":"msg_test","type":"message","role":"assistant","model":"claude-sonnet-5-5",
                 "content":[%s],"stop_reason":"%s","stop_sequence":null,
                 "usage":{"input_tokens":1,"output_tokens":1}}
                """.formatted(contentBlock, stopReason);
    }

    record TripRequest(String destination, int days) {}

    static class PlaceTool {

        final List<String> lookups = new ArrayList<>();

        @Tool(description = "Look up a place by name")
        String placeLookup(String name) {
            lookups.add(name);
            return "found";
        }
    }
}
