package com.investmenttracker.analyticsservice.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.http.Fault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;

public class MarketClientTest {
    WireMockServer wireMockServer;
    MarketClient marketClient;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMockServer.start();
        RestClient restClient = RestClient.builder()
                .baseUrl(wireMockServer.baseUrl())
                .build();
        marketClient = new MarketClient(restClient);
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void shouldReturnPriceWhenMarketServiceRespondsSuccessfully() {
        wireMockServer.stubFor(get(urlPathEqualTo("/prices/AAPL")).willReturn(okJson(
                """ 
{
"ticker": "AAPL",
"currentPrice": 100.00,
"currency": "USD",
"provider": "TestProvider",
"updatedAt": "2026-12-10T10:00:00Z"
}
"""
        )));

        var response = marketClient.getPrice("AAPL");

        Assertions.assertNotNull(response);
        Assertions.assertEquals("AAPL", response.ticker());
        Assertions.assertEquals(0, new BigDecimal("100.00").compareTo(response.currentPrice()));
        Assertions.assertEquals(Currency.getInstance("USD"), response.currency());
        Assertions.assertEquals("TestProvider", response.provider());
        Assertions.assertEquals(Instant.parse("2026-12-10T10:00:00Z"), response.updatedAt());
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/prices/AAPL")));
    }

    @Test
    void shouldThrowNotFoundExceptionWhenMarketPriceDoesNotExist() {
        wireMockServer.stubFor(get(urlPathEqualTo("/prices/UNKNOWN")).willReturn(notFound()));
        Assertions.assertThrows(HttpClientErrorException.NotFound.class, () -> marketClient.getPrice("UNKNOWN"));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/prices/UNKNOWN")));
    }

    @Test
    void shouldThrowResourceAccessExceptionWhenMarketPriceIsUnavailable() {
        wireMockServer.stubFor(get(urlPathEqualTo("/prices/AAPL"))
                .willReturn(aResponse().withFault(Fault.EMPTY_RESPONSE)));
        Assertions.assertThrows(ResourceAccessException.class, () -> marketClient.getPrice("AAPL"));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/prices/AAPL")));
    }

    @Test
    void shouldThrowExceptionWhenMarketDataServiceReturnsNullResponse() {
        wireMockServer.stubFor(get(urlPathEqualTo("/prices/AAPL")).willReturn(ok()));
        Assertions.assertThrows(RestClientException.class, () -> marketClient.getPrice("AAPL"));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/prices/AAPL")));
    }
}
