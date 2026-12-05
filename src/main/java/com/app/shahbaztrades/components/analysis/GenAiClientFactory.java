package com.app.shahbaztrades.components.analysis;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GenAiClientFactory {

    private final String apiVersion;
    private final Map<String, Client> clientCache = new ConcurrentHashMap<>();

    public GenAiClientFactory(@Value("${genai.api-version:v1beta}") String apiVersion) {
        this.apiVersion = apiVersion;
    }

    public Client getClient(String apiKey) {
        return clientCache.computeIfAbsent(apiKey, key -> Client.builder()
                .apiKey(key)
                .httpOptions(
                        HttpOptions.builder()
                                .apiVersion(apiVersion)
                                .build()
                )
                .build());
    }
}
