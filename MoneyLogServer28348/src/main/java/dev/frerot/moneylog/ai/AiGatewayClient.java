package dev.frerot.moneylog.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Minimal client for the Vercel AI Gateway's OpenAI-compatible chat completions endpoint.
 * The model is a "provider/model" id, so switching provider is only a change to AI_MODEL in .env.
 */
public class AiGatewayClient {

    /** The gateway refused the request because of a rate limit (the free tier allows a few requests a minute). */
    public static class RateLimitedException extends IOException {
        private static final long serialVersionUID = 1L;

        public RateLimitedException(String message) {
            super(message);
        }
    }

    /** One chat message sent to the model. role is "user" or "assistant". */
    public record Message(String role, String content) {
    }

    public static final String DEFAULT_BASE_URL = "https://ai-gateway.vercel.sh/v1";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper json = new ObjectMapper();
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public AiGatewayClient(String apiKey, String model, String baseUrl) {
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public String model() {
        return model;
    }

    /**
     * Sends a system prompt plus the conversation and returns the assistant's reply, which is asked to be a JSON
     * object. maxTokens must leave room for hidden reasoning: reasoning models spend part of it before they answer.
     */
    public String completeJson(String system, List<Message> conversation, int maxTokens) throws IOException {
        ObjectNode body = json.createObjectNode();
        body.put("model", model);
        body.put("temperature", 0);
        body.put("max_tokens", maxTokens);
        body.put("reasoning_effort", "low");
        body.putObject("response_format").put("type", "json_object");
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", system);
        for (Message message : conversation) {
            messages.addObject().put("role", message.role()).put("content", message.content());
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();

        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while waiting for the AI Gateway", e);
        }

        if (response.statusCode() == 429) {
            throw new RateLimitedException("AI Gateway rate limit: " + abbreviate(response.body(), 200));
        }
        if (response.statusCode() / 100 != 2) {
            throw new IOException("AI Gateway returned HTTP " + response.statusCode() + ": "
                    + abbreviate(response.body(), 300));
        }
        JsonNode choice = json.readTree(response.body()).path("choices").path(0);
        JsonNode content = choice.path("message").path("content");
        if (!content.isTextual() || content.asText().isBlank()) {
            throw new IOException("AI Gateway returned no content (finish_reason "
                    + choice.path("finish_reason").asText("unknown") + ")");
        }
        return content.asText();
    }

    private static String abbreviate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }
}
