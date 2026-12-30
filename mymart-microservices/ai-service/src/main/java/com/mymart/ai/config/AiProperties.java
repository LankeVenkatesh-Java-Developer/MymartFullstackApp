package com.mymart.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "ai.providers")
public class AiProperties {

    private Provider groq = new Provider();
    private Provider gemini = new Provider();

    @Data
    public static class Provider {
        private String apiKey = "";
        private String baseUrl = "";
        private String model = "";

        public boolean isConfigured() {
            return apiKey != null && !apiKey.isBlank();
        }
    }
}
