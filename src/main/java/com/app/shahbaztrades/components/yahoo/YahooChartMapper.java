package com.app.shahbaztrades.components.yahoo;

import com.app.shahbaztrades.model.dto.market.Candle;
import com.app.shahbaztrades.model.dto.yahoo.YahooChartResponse;
import com.app.shahbaztrades.util.DateUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Maps raw {@link YahooChartResponse} payloads intochronologically ordered {@link Candle}s.
 */
@Component
public class YahooChartMapper {

    public List<Candle> toCandles(YahooChartResponse response) {
        if (response == null || response.getChart() == null || response.getChart().getResult() == null) {
            return Collections.emptyList();
        }

        var resultData = response.getChart().getResult().getFirst();
        var timestamps = resultData.getTimestamp();
        var quote = resultData.getIndicators().getQuote().getFirst();

        List<Candle> list = new ArrayList<>();
        for (int i = 0; i < timestamps.size(); i++) {
            Long vol = quote.getVolume().get(i);
            Double open = quote.getOpen().get(i);

            if (vol != null && vol > 0 && open != null && open != 0) {
                list.add(Candle.builder()
                        .open(round(open))
                        .high(round(quote.getHigh().get(i)))
                        .low(round(quote.getLow().get(i)))
                        .close(round(quote.getClose().get(i)))
                        .timestamp(Instant.ofEpochSecond(timestamps.get(i)).atZone(DateUtil.IST_ZONE))
                        .build());
            }
        }

        Collections.reverse(list);
        return list;
    }

    private double round(Double value) {
        return (value == null) ? 0.0 :
                BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
