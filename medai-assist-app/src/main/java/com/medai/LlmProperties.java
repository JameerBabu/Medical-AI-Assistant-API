package com.medai;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.Map;

@ConfigurationProperties("llm")
public record LlmProperties(int maxTokens, Map<String, Provider> providers) {
    public record Provider(String apiKey, String model, String url) {
        boolean ready() {
            return !apiKey.isBlank() && !model.isBlank();
        }
    }
}
