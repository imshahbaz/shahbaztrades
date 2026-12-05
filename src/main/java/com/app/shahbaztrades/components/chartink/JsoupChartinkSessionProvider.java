package com.app.shahbaztrades.components.chartink;

import com.app.shahbaztrades.util.Constants;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Component
public class JsoupChartinkSessionProvider implements ChartinkSessionProvider {

    private static final String TOKEN_KEY = "XSRF-TOKEN";
    private static final String BASE_URL = "https://chartink.com";

    private volatile String cookieHeaderValue = "";

    @Override
    public String fetchCsrfToken() {
        Connection.Response res;
        try {
            res = Jsoup.connect(BASE_URL)
                    .userAgent(Constants.DEFAULT_UA)
                    .method(Connection.Method.GET)
                    .execute();
        } catch (IOException e) {
            return null;
        }

        String rawCookie = res.cookie(TOKEN_KEY);
        if (rawCookie == null) {
            return null;
        }

        cookieHeaderValue = res.cookies().entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("; "));

        return URLDecoder.decode(rawCookie, StandardCharsets.UTF_8);
    }

    @Override
    public String cookieHeader() {
        return cookieHeaderValue;
    }
}
