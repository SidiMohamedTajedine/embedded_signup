package com.example.myproject.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// src/main/java/com/mycompany/myapp/config/GraphApiProperties.java
@Component
@ConfigurationProperties(prefix = "graph.api")
public class GraphApiProperties {

    /**
     * Base URL de l’API Graph : par défaut https://graph.facebook.com/v18.0
     */
    private String baseUrl = "https://graph.facebook.com/v22.0";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }
}
