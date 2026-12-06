package com.app.shahbaztrades.components.rupeezy;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scrapes leverage out of Rupeezy's margin page. Rupeezy publishes no API for this, so the figures
 * are read from embedded JSON in the HTML — hence the pattern rather than a parser.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RupeezyMarginParser {

    private static final Pattern MARGIN_PATTERN =
            Pattern.compile("\\{\\\\\"exchange\\\\\":\\\\\"NSE_EQ\\\\\".*?\\\\\"series\\\\\":\\\\\"EQ\\\\\"}");

    public record ParsedMargin(String symbol, String name, BigDecimal leverage) {
    }

    /**
     * Parses each NSE_EQ equity entry from the Rupeezy margin page HTML, keyed by trading symbol.
     */
    public static Map<String, ParsedMargin> parse(String html) {
        Map<String, ParsedMargin> result = new HashMap<>();
        Matcher matcher = MARGIN_PATTERN.matcher(html);

        while (matcher.find()) {
            String json = matcher.group()
                    .replace("\\\"", "\"")
                    .replace("\\u0026", "&");

            String symbol = extract(json, "\"symbol\":\"", "\"");
            if (StringUtils.isEmpty(symbol)) {
                continue;
            }

            String stockName = extract(json, "\"security_desc\":\"", "\"");
            String leverage = extract(json, "\"margin_multiplier\":", ",");
            result.put(symbol, new ParsedMargin(
                    symbol,
                    StringUtils.isEmpty(stockName) ? null : stockName,
                    NumberUtils.isCreatable(leverage) ? new BigDecimal(leverage) : null
            ));
        }
        return result;
    }

    private static String extract(String text, String start, String end) {
        int s = text.indexOf(start);
        if (s == -1) return "";

        s += start.length();
        int e = text.indexOf(end, s);

        if (e == -1) return text.substring(s);
        return text.substring(s, e);
    }
}
