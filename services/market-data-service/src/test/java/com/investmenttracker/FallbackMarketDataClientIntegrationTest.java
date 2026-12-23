package com.investmenttracker;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.investmenttracker.client.AlphaVantageMarketClient;
import com.investmenttracker.client.FallbackMarketDataClient;
import com.investmenttracker.client.FinnHubMarketClient;
import com.investmenttracker.config.AlphaVantageProperties;
import com.investmenttracker.config.FinnHubProperties;
import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.exception.NoAvailableMarketDataProviderException;
import com.investmenttracker.exception.ProviderExceptionMapper;
import com.investmenttracker.model.Currency;
import com.investmenttracker.model.MarketDataProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

public class FallbackMarketDataClientIntegrationTest {
    private WireMockServer alphavantageServer;
    private WireMockServer finnhubServer;
    private ProviderExceptionMapper exceptionMapper;
    private FallbackMarketDataClient fallbackMarketDataClient;

    @BeforeEach
    public void setUp() {
        alphavantageServer = new WireMockServer(options().dynamicPort());
        finnhubServer = new WireMockServer(options().dynamicPort());
        exceptionMapper = new ProviderExceptionMapper();
        alphavantageServer.start();
        finnhubServer.start();
        AlphaVantageProperties alphaVantageProperties = new AlphaVantageProperties();
        FinnHubProperties finnhubProperties = new FinnHubProperties();
        alphaVantageProperties.setBaseUrl(alphavantageServer.baseUrl());
        finnhubProperties.setBaseUrl(finnhubServer.baseUrl());
        alphaVantageProperties.setApiKey("test");
        finnhubProperties.setApiKey("test");
        RestClient alphavantageRestClient = RestClient.builder().baseUrl(alphaVantageProperties.getBaseUrl()).build();
        RestClient finnhubRestClient = RestClient.builder().baseUrl(finnhubProperties.getBaseUrl()).build();
        AlphaVantageMarketClient alphaVantageMarketClient = new AlphaVantageMarketClient(alphaVantageProperties, alphavantageRestClient, exceptionMapper);
        FinnHubMarketClient finnHubMarketClient= new FinnHubMarketClient(finnhubProperties, finnhubRestClient, exceptionMapper);
        fallbackMarketDataClient = new FallbackMarketDataClient(List.of(alphaVantageMarketClient, finnHubMarketClient));
    }

    @Test
    void shouldFallbackToFinnhubWhenAlphaVantageResponse500(){
        alphavantageServer.stubFor(get(urlPathEqualTo("/query"))
                .willReturn(serverError()));
        finnhubServer.stubFor(get(urlPathEqualTo("/quote"))
                .willReturn(okJson("""
{
"c": 150.25,
"d": 2.15,
"dp": 1.45,
"h": 152.00,
"l": 148.50,
"o": 149.00,
"pc": 148.10,
"t": 1798020000
}

""")));
        PriceDto fallbackMarketDataClientPrice = fallbackMarketDataClient.getPrice("AAPL");
        Assertions.assertEquals("AAPL",fallbackMarketDataClientPrice.ticker());
        Assertions.assertEquals(0,new BigDecimal("150.25").compareTo(fallbackMarketDataClientPrice.currentPrice()));
        Assertions.assertEquals(Currency.USD, fallbackMarketDataClientPrice.currency());
        Assertions.assertEquals(MarketDataProvider.FINNHUB,fallbackMarketDataClientPrice.provider());

        alphavantageServer.verify(1, getRequestedFor(urlPathEqualTo("/query")));
        finnhubServer.verify(1, getRequestedFor(urlPathEqualTo("/quote")));

    }
    @Test
    void shouldThrowExceptionWhenAllProvidersAreUnavailable() {
        alphavantageServer.stubFor(get(urlPathEqualTo("/query"))
                .willReturn(serverError()));
        finnhubServer.stubFor(get(urlPathEqualTo("/quote"))
                .willReturn(aResponse().withStatus(503)));
        Assertions.assertThrows(NoAvailableMarketDataProviderException.class,
                () -> fallbackMarketDataClient.getPrice("AAPL"));
        alphavantageServer.verify(1, getRequestedFor(urlPathEqualTo("/query")));
        finnhubServer.verify(1, getRequestedFor(urlPathEqualTo("/quote")));
    }
}
