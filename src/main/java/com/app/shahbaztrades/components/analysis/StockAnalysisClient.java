package com.app.shahbaztrades.components.analysis;

import com.app.shahbaztrades.model.dto.market.Candle;

import java.util.List;

public interface StockAnalysisClient {

    String getGenAiStockAnalysis(String symbol, List<Candle> data, String apiKey);
}
