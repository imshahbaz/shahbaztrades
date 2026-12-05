package com.app.shahbaztrades.components.analysis;

import com.app.shahbaztrades.model.dto.market.Candle;
import com.google.genai.Client;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class GenAiClient implements StockAnalysisClient {

    private final GenAiClientFactory clientFactory;
    private final StockAnalysisPromptBuilder promptBuilder;
    private final String model;
    private final float temperature;
    private final float topP;
    private final int seed;

    public GenAiClient(
            GenAiClientFactory clientFactory,
            StockAnalysisPromptBuilder promptBuilder,
            @Value("${genai.model:gemini-2.5-flash}") String model,
            @Value("${genai.temperature:0.0}") float temperature,
            @Value("${genai.top-p:0.1}") float topP,
            @Value("${genai.seed:21}") int seed
    ) {
        this.clientFactory = clientFactory;
        this.promptBuilder = promptBuilder;
        this.model = model;
        this.temperature = temperature;
        this.topP = topP;
        this.seed = seed;
    }

    @Override
    public String getGenAiStockAnalysis(String symbol, List<Candle> data, String apiKey) {
        log.info("Invoking Gemini Quant Analysis engine for target ticker: {}", symbol);

        String finalPrompt = promptBuilder.buildUserPrompt(symbol, data);
        Client client = clientFactory.getClient(apiKey);

        GenerateContentConfig config = GenerateContentConfig.builder()
                .systemInstruction(promptBuilder.systemInstruction())
                .temperature(temperature)
                .topP(topP)
                .seed(seed)
                .responseMimeType("application/json")
                .responseSchema(promptBuilder.responseSchema())
                .build();

        try {
            GenerateContentResponse response = client.models.generateContent(model, finalPrompt, config);
            if (response == null || response.text() == null) {
                throw new IllegalStateException("Empty response matrix returned from target execution model context.");
            }
            return response.text();
        } catch (Exception e) {
            log.error("Fatal exception during content generation flow mapping", e);
            return null;
        }
    }
}
