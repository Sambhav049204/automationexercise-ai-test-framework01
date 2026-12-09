package com.automationexercise.tests.ai;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

import com.automationexercise.framework.ai.client.AiException;
import com.automationexercise.framework.ai.client.OpenAIClient;
import com.automationexercise.framework.ai.model.AiRequest;
import com.automationexercise.framework.ai.model.AiMessage;
import com.automationexercise.framework.ai.model.AiResponse;
import com.automationexercise.framework.ai.model.OutputSchema;
import com.automationexercise.framework.ai.model.ToolSpec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/** Runs the real client against a local fake server: offline, free and deterministic. */
public class OpenAIClientTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private record Reply(int status, String body) {
    }

    private HttpServer server;
    private final Deque<Reply> replies = new ArrayDeque<>();
    private final List<JsonNode> requests = new ArrayList<>();
    private final List<String> authHeaders = new ArrayList<>();
    private OpenAIClient client;

    @BeforeMethod
    public void startServer() throws IOException {
        replies.clear();
        requests.clear();
        authHeaders.clear();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            requests.add(MAPPER.readTree(exchange.getRequestBody()));
            authHeaders.add(exchange.getRequestHeaders().getFirst("Authorization"));
            Reply reply = replies.isEmpty() ? new Reply(500, "{}") : replies.poll();
            byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(reply.status(), bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        client = new OpenAIClient(baseUrl, "test-key-not-real", "test-model", 500, Duration.ofSeconds(5));
    }

    @AfterMethod(alwaysRun = true)
    public void stopServer() {
        server.stop(0);
    }

    private static String textAnswer(String text) {
        return """
                {"choices":[{"message":{"role":"assistant","content":"%s"}}],
                 "usage":{"prompt_tokens":12,"completion_tokens":3}}
                """.formatted(text);
    }

    @Test
    public void sendsModelMessagesAndKeyAndReadsTextAndUsage() {
        replies.add(new Reply(200, textAnswer("hello")));

        AiResponse response = client.complete(AiRequest.simple("be brief", "say hello"));

        assertEquals(response.text(), "hello");
        assertEquals(response.usage().inputTokens(), 12);
        assertEquals(response.usage().outputTokens(), 3);
        JsonNode sent = requests.get(0);
        assertEquals(sent.path("model").asText(), "test-model");
        assertEquals(sent.path("max_completion_tokens").asInt(), 500);
        assertEquals(sent.path("messages").get(0).path("role").asText(), "system");
        assertEquals(sent.path("messages").get(1).path("content").asText(), "say hello");
        assertEquals(authHeaders.get(0), "Bearer test-key-not-real");
    }

    @Test
    public void sendsToolsAndSchemaAndParsesToolCalls() throws IOException {
        replies.add(new Reply(200, """
                {"choices":[{"message":{"role":"assistant","content":null,"tool_calls":[
                  {"id":"call_1","type":"function","function":{"name":"explore_page","arguments":"{\\"path\\":\\"/login\\"}"}}
                ]}}],"usage":{"prompt_tokens":20,"completion_tokens":7}}
                """));
        JsonNode params = MAPPER.readTree("{\"type\":\"object\",\"properties\":{\"path\":{\"type\":\"string\"}}}");
        JsonNode schema = MAPPER.readTree("{\"type\":\"object\",\"properties\":{\"verdict\":{\"type\":\"string\"}}}");
        AiRequest request = new AiRequest(List.of(AiMessage.user("explore the login page")),
                List.of(new ToolSpec("explore_page", "Records a page", params)),
                new OutputSchema("triage", schema));

        AiResponse response = client.complete(request);

        assertTrue(response.hasToolCalls());
        assertEquals(response.toolCalls().get(0).id(), "call_1");
        assertEquals(response.toolCalls().get(0).name(), "explore_page");
        assertEquals(response.toolCalls().get(0).arguments().path("path").asText(), "/login");
        JsonNode sent = requests.get(0);
        assertEquals(sent.path("tools").get(0).path("function").path("name").asText(), "explore_page");
        assertEquals(sent.path("response_format").path("type").asText(), "json_schema");
        assertEquals(sent.path("response_format").path("json_schema").path("name").asText(), "triage");
    }

    @Test
    public void retriesRateLimitThenSucceeds() {
        replies.add(new Reply(429, "{\"error\":{\"message\":\"Rate limit reached\"}}"));
        replies.add(new Reply(200, textAnswer("after retry")));

        AiResponse response = client.complete(AiRequest.simple("s", "u"));

        assertEquals(response.text(), "after retry");
        assertEquals(requests.size(), 2);
    }

    @Test
    public void doesNotRetryBadRequest() {
        replies.add(new Reply(400, "{\"error\":{\"message\":\"Unknown parameter\"}}"));

        AiException error = expectThrows(AiException.class, () -> client.complete(AiRequest.simple("s", "u")));

        assertFalse(error.isRetryable());
        assertTrue(error.getMessage().contains("HTTP 400") && error.getMessage().contains("Unknown parameter"),
                error.getMessage());
        assertEquals(requests.size(), 1);
    }

    @Test
    public void reportsRefusal() {
        replies.add(new Reply(200, "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"refusal\":\"No.\"}}]}"));

        AiException error = expectThrows(AiException.class, () -> client.complete(AiRequest.simple("s", "u")));

        assertTrue(error.getMessage().contains("refused"), error.getMessage());
    }
}
