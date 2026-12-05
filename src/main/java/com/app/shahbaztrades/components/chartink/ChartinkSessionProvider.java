package com.app.shahbaztrades.components.chartink;

/**
 * Acquires and holds the CSRF token and session cookie header required by Chartink endpoints.
 */
public interface ChartinkSessionProvider {

    /**
     * Fetches a fresh CSRF token and updates the associated session cookies.
     *
     * @return decoded XSRF token, or {@code null} if the request or cookie lookup fails
     */
    String fetchCsrfToken();

    /**
     * @return the {@code Cookie} header value from the most recent {@link #fetchCsrfToken()} call
     */
    String cookieHeader();
}
