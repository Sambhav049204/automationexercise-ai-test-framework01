package com.automationexercise.framework.ai.client;

import com.automationexercise.framework.ai.model.AiMessage;
import com.automationexercise.framework.ai.model.AiRequest;
import com.automationexercise.framework.ai.model.AiResponse;
import com.automationexercise.framework.ai.model.ToolCall;
import com.automationexercise.framework.ai.model.ToolSpec;
import com.automationexercise.framework.ai.model.Usage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * {@link AIClient} for OpenAI's Chat Completions endpoint ({@code POST <ai.base.url>/chat/completions}).
 * Supports tools (function calling) and structured output (JSON schema). Retries rate limits, timeouts and
 * server errors with exponential backoff. Prompts and answers are never logged: only sizes and token counts.
 */
public class OpenAIClient implements AIClient {

    private static final Logger LOG = LogManager.getLogger(OpenAIClient.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration FIRST_BACKOFF = Duration.ofSeconds(2);

    private final HttpClient http;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int maxOutputTokens;
    private final Duration timeout;

    /** Uses the settings from {@link AiConfig}. Fails fast if the API key or model is missing. */
    public OpenAIClient() {
        this(AiConfig.baseUrl(), AiConfig.apiKey(), AiConfig.model(), AiConfig.maxOutputTokens(), AiConfig.timeout());
    }

    public OpenAIClient(String baseUrl, String apiKey, String model, int maxOutputTokens, Duration timeout) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.maxOutputTokens = maxOutputTokens;
        this.timeout = timeout;
        this.http = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public AiResponse complete(AiRequest request) {
        String body = toJson(buildBody(request));
        AiException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return send(body);
            } catch (AiException e) {
                last = e;
                if (!e.isRetryable() || attempt == MAX_ATTEMPTS) {
                    throw e;
                }
                Duration wait = FIRST_BACKOFF.multipliedBy(1L << (attempt - 1));
                LOG.warn("Model call failed (attempt {} of {}), retrying in {}s: {}",
                        attempt, MAX_ATTEMPTS, wait.toSeconds(), e.getMessage());
                sleep(wait);
            }
        }
        throw last; // unreachable: the loop either returns or throws
    }

    // ----- request -----

    ObjectNode buildBody(AiRequest request) {
        ObjectNode body = MAPPER.createObjectNode();
        body.put("model", model);
        body.put("max_completion_tokens", maxOutputTokens);

        ArrayNode messages = body.putArray("messages");
        for (AiMessage message : request.messages()) {
            messages.add(toJson(message));
        }

        if (!request.tools().isEmpty()) {
            ArrayNode tools = body.putArray("tools");
            for (ToolSpec spec : request.tools()) {
                ObjectNode function = MAPPER.createObjectNode();
                function.put("name", spec.name());
                function.put("description", spec.description());
                function.set("parameters", spec.parametersSchema());
                ObjectNode tool = tools.addObject();
                tool.put("type", "function");
                tool.set("function", function);
            }
        }

        if (request.outputSchema() != null) {
            ObjectNode jsonSchema = MAPPER.createObjectNode();
            jsonSchema.put("name", request.outputSchema().name());
            jsonSchema.set("schema", request.outputSchema().schema());
            jsonSchema.put("strict", true);
            ObjectNode format = body.putObject("response_format");
            format.put("type", "json_schema");
            format.set("json_schema", jsonSchema);
        }
        return body;
    }

    private static ObjectNode toJson(AiMessage message) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("role", message.role().name().toLowerCase(Locale.ROOT));
        node.put("content", message.content());
        if (message.toolCallId() != null) {
            node.put("tool_call_id", message.toolCallId());
        }
        if (!message.toolCalls().isEmpty()) {
            ArrayNode calls = node.putArray("tool_calls");
            for (ToolCall call : message.toolCalls()) {
                ObjectNode function = MAPPER.createObjectNode();
                function.put("name", call.name());
                function.put("arguments", call.arguments().toString());
                ObjectNode item = calls.addObject();
                item.put("id", call.id());
                item.put("type", "function");
                item.set("function", function);
            }
        }
        return node;
    }

    // ----- transport -----

    private AiResponse send(String body) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                .timeout(timeout)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (HttpTimeoutException e) {
            throw new AiException("Model call timed out after " + timeout.toSeconds() + "s", true, e);
        } catch (IOException e) {
            throw new AiException("Network error calling the model: " + e.getMessage(), true, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiException("Interrupted while calling the model", false, e);
        }

        int status = response.statusCode();
        if (status != 200) {
            boolean retryable = status == 408 || status == 409 || status == 429 || status >= 500;
            throw new AiException("Model call failed with HTTP " + status + ": " + errorMessage(response.body()),
                    retryable, null);
        }
        return parse(response.body());
    }

    AiResponse parse(String responseBody) {
        JsonNode root;
        try {
            root = MAPPER.readTree(responseBody);
        } catch (JsonProcessingException e) {
            throw new AiException("The model's answer is not valid JSON", false, e);
        }
        JsonNode message = root.path("choices").path(0).path("message");
        if (message.isMissingNode()) {
            throw new AiException("The model's answer has no choices", false, null);
        }
        if (message.hasNonNull("refusal")) {
            throw new AiException("The model refused: " + message.path("refusal").asText(), false, null);
        }

        List<ToolCall> calls = new ArrayList<>();
        for (JsonNode call : message.path("tool_calls")) {
            String arguments = call.path("function").path("arguments").asText("{}");
            try {
                calls.add(new ToolCall(call.path("id").asText(), call.path("function").path("name").asText(),
                        MAPPER.readTree(arguments.isBlank() ? "{}" : arguments)));
            } catch (JsonProcessingException e) {
                throw new AiException("The model sent invalid JSON arguments for tool "
                        + call.path("function").path("name").asText(), false, e);
            }
        }

        JsonNode usageNode = root.path("usage");
        Usage usage = new Usage(usageNode.path("prompt_tokens").asInt(0), usageNode.path("completion_tokens").asInt(0));
        LOG.info("Model answered: {} tool call(s), {} input + {} output tokens",
                calls.size(), usage.inputTokens(), usage.outputTokens());
        return new AiResponse(message.path("content").asText(""), calls, usage);
    }

    private static String errorMessage(String body) {
        try {
            String message = MAPPER.readTree(body).path("error").path("message").asText("");
            return message.isBlank() ? "(no error message)" : message;
        } catch (JsonProcessingException e) {
            return "(unreadable error body)";
        }
    }

    private static String toJson(ObjectNode node) {
        try {
            return MAPPER.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new AiException("Could not build the model request", false, e);
        }
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiException("Interrupted while waiting to retry", false, e);
        }
    }
}
