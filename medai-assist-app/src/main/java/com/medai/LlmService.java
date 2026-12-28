package com.medai;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class LlmService {
    public record Message(String role, String content) {}

    private final LlmProperties props;
    private final RestClient http;

    public LlmService(LlmProperties props) {
        this.props = props;
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build());
        factory.setReadTimeout(Duration.ofMinutes(3));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    public List<Map<String, String>> available() {
        return props.providers().entrySet().stream()
                .filter(e -> e.getValue().ready())
                .map(e -> Map.of("id", e.getKey(), "model", e.getValue().model()))
                .toList();
    }

    public String chat(String provider, String system, List<Message> messages) {
        var p = props.providers().get(provider);
        if (p == null || !p.ready()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provider not configured: " + provider);
        }
        try {
            String text = switch (provider) {
                case "claude" -> claude(p, system, messages);
                case "gemini" -> gemini(p, system, messages);
                default -> openAi(provider, p, system, messages);
            };
            if (text.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The model returned no text");
            }
            return text;
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    provider + " error " + e.getStatusCode().value() + ": " + e.getResponseBodyAsString());
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not reach " + provider);
        }
    }

    private JsonNode post(String url, Map<String, String> headers, Object body) {
        return http.post().uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .headers(h -> headers.forEach(h::set))
                .body(body)
                .retrieve()
                .body(JsonNode.class);
    }

    private String claude(LlmProperties.Provider p, String system, List<Message> messages) {
        JsonNode res = post(p.url(),
                Map.of("x-api-key", p.apiKey(), "anthropic-version", "2023-06-01"),
                Map.of("model", p.model(), "max_tokens", props.maxTokens(),
                        "system", system, "messages", messages));
        StringBuilder out = new StringBuilder();
        res.path("content").forEach(b -> out.append(b.path("text").asText("")));
        return out.toString();
    }

    private String openAi(String name, LlmProperties.Provider p, String system, List<Message> messages) {
        List<Message> all = new ArrayList<>();
        all.add(new Message("system", system));
        all.addAll(messages);
        // OpenAI and local servers use different names for the output limit
        String limit = name.equals("openai") ? "max_completion_tokens" : "max_tokens";
        JsonNode res = post(p.url(),
                Map.of("Authorization", "Bearer " + p.apiKey()),
                Map.of("model", p.model(), "messages", all, limit, props.maxTokens()));
        return res.path("choices").path(0).path("message").path("content").asText("");
    }

    private String gemini(LlmProperties.Provider p, String system, List<Message> messages) {
        var contents = messages.stream().map(m -> Map.of(
                "role", m.role().equals("assistant") ? "model" : "user",
                "parts", List.of(Map.of("text", m.content())))).toList();
        JsonNode res = post(p.url() + "/" + p.model() + ":generateContent",
                Map.of("x-goog-api-key", p.apiKey()),
                Map.of("systemInstruction", Map.of("parts", List.of(Map.of("text", system))),
                        "contents", contents,
                        "generationConfig", Map.of("maxOutputTokens", props.maxTokens())));
        StringBuilder out = new StringBuilder();
        res.path("candidates").path(0).path("content").path("parts")
                .forEach(part -> out.append(part.path("text").asText("")));
        return out.toString();
    }
}
