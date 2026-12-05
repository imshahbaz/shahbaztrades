package com.app.shahbaztrades.components.chartink;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class ChartinkClientTest {

    @Mock
    private ChartinkSessionProvider sessionProvider;

    private MockRestServiceServer server;
    private ChartinkClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder testBuilder = RestClient.builder().baseUrl("https://chartink.com");
        server = MockRestServiceServer.bindTo(testBuilder).build();
        RestClient mockRestClient = testBuilder.build();

        RestClient.Builder builder = mock(RestClient.Builder.class, RETURNS_SELF);
        when(builder.build()).thenReturn(mockRestClient);
        client = new ChartinkClient(builder, sessionProvider);
    }

    @Test
    void fetchCsrfToken_delegatesToSessionProvider() {
        when(sessionProvider.fetchCsrfToken()).thenReturn("xsrf-123");

        assertEquals("xsrf-123", client.fetchCsrfToken());
    }

    @Test
    void fetchData_postsToScreenerWithCsrfAndSessionCookie() {
        when(sessionProvider.cookieHeader()).thenReturn("XSRF-TOKEN=abc; chartink_session=xyz");
        server.expect(requestTo("https://chartink.com/screener/process"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-XSRF-TOKEN", "tok-1"))
                .andExpect(header("Cookie", "XSRF-TOKEN=abc; chartink_session=xyz"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        String response = client.fetchData("tok-1", Map.of("scan_clause", "( {cash} )"));

        assertEquals("{\"data\":[]}", response);
        server.verify();
    }

    @Test
    void fetchBackTestData_postsToBacktestEndpoint() {
        when(sessionProvider.cookieHeader()).thenReturn("chartink_session=xyz");
        server.expect(requestTo("https://chartink.com/backtest/process"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-XSRF-TOKEN", "tok-2"))
                .andRespond(withSuccess("{\"metaData\":{}}", MediaType.APPLICATION_JSON));

        String response = client.fetchBackTestData("tok-2", Map.of("scan_clause", "( {cash} )"));

        assertEquals("{\"metaData\":{}}", response);
        server.verify();
    }
}
