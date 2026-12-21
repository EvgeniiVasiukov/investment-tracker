package com.investmenttracker;

import com.investmenttracker.client.FallbackMarketDataClient;
import com.investmenttracker.client.ProviderMarketDataClient;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

public class FallbackMarketDataClientTest {
    private ProviderMarketDataClient alphavantageClient;
    private ProviderMarketDataClient finnhubClient;
    private FallbackMarketDataClient fallbackClient;

    @BeforeEach
    public void setUp() {
        alphavantageClient = Mockito.mock(ProviderMarketDataClient.class);
        finnhubClient = Mockito.mock(ProviderMarketDataClient.class);
        List<ProviderMarketDataClient> clients = List.of(alphavantageClient, finnhubClient);
        fallbackClient = new FallbackMarketDataClient(clients);
    }

}
