package com.app.shahbaztrades.components.analysis;

import com.app.shahbaztrades.model.dto.market.Candle;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import com.google.genai.types.Schema;
import com.google.genai.types.Type;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class StockAnalysisPromptBuilder {

    private static final String SYSTEM_INSTRUCTION = """
            You are a professional NSE technical analyst and quant trader.
            
            TASK:
            Using ONLY the provided daily OHLC data (1 month), predict TOMORROW'S PRICE RANGE.
            
            STRICT RULES:
            - Do NOT use news, fundamentals, sentiment, or assumptions.
            - Do NOT guess.
            - Base analysis strictly on price action and volatility.
            - Assume tomorrow is a normal trading session (no gap unless justified by data).
            
            ANALYSIS REQUIREMENTS:
            1. Identify the current short-term trend (Bullish / Bearish / Sideways).
            2. Detect key support and resistance levels using recent highs/lows.
            3. Measure volatility using:
               - Average true range approximation
               - Recent candle ranges
            4. Identify momentum:
               - Higher highs / higher lows OR lower highs / lower lows
            5. Determine likely price behavior for NEXT trading day only.
            
            PREDICTION OUTPUT:
            - Provide a realistic TOMORROW LOW and TOMORROW HIGH range.
            - The range must be achievable within normal NSE intraday volatility.
            - Do NOT give extreme or unlikely levels.
            
            OUTPUT FORMAT:
            Return ONLY valid, minified JSON.
            No explanation outside JSON.
            No markdown.
            No extra text.""";

    public Content systemInstruction() {
        return Content.builder()
                .role("user")
                .parts(List.of(Part.builder().text(SYSTEM_INSTRUCTION).build()))
                .build();
    }

    public String buildUserPrompt(String symbol, List<Candle> data) {
        String dataRows = data.stream()
                .map(d -> String.format("%s|%.2f|%.2f|%.2f|%.2f",
                        d.timestamp().toLocalDate(), d.open(), d.high(), d.low(), d.close()))
                .collect(Collectors.joining("\n"));

        return String.format("""
                        Stock: %s
                        Data format: Date|Open|High|Low|Close (Daily candles)
                        
                        OHLC DATA (Latest → Oldest):
                        %s
                        
                        Predict tomorrow's intraday range.""",
                symbol, dataRows);
    }

    public Schema responseSchema() {
        return Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(Map.of(
                        "action", Schema.builder()
                                .type(Type.Known.STRING)
                                .enum_(List.of("BUY", "SELL", "HOLD"))
                                .build(),
                        "trend", Schema.builder()
                                .type(Type.Known.STRING)
                                .enum_(List.of("BULLISH", "BEARISH", "SIDEWAYS"))
                                .build(),
                        "tomorrow_low", Schema.builder().type(Type.Known.NUMBER).build(),
                        "tomorrow_high", Schema.builder().type(Type.Known.NUMBER).build(),
                        "confidence", Schema.builder().type(Type.Known.INTEGER).build(),
                        "reasoning", Schema.builder().type(Type.Known.STRING).build()
                ))
                .required(List.of("action", "trend", "tomorrow_low", "tomorrow_high", "confidence", "reasoning"))
                .build();
    }
}
