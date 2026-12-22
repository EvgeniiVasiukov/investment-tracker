package com.investmenttracker;

import com.investmenttracker.client.FallbackMarketDataClient;
import com.investmenttracker.client.ProviderMarketDataClient;
import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.exception.NoAvailableMarketDataProviderException;
import com.investmenttracker.exception.NonRecoverableProviderException;
import com.investmenttracker.exception.RecoverableProviderException;
import com.investmenttracker.model.Currency;
import com.investmenttracker.model.MarketDataProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.Instant;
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

    @Test
    void shouldReturnPriceFromFirstProviderWithoutCallingFallback() {
        var expectedPrice = createPriceDto(MarketDataProvider.ALPHA_VANTAGE);
        Mockito.when(alphavantageClient.getPrice("AAPL"))
                .thenReturn(expectedPrice);
        var actualPrice = fallbackClient.getPrice("AAPL");
        Assertions.assertEquals(expectedPrice, actualPrice);
        Mockito.verify(alphavantageClient, Mockito.times(1))
                .getPrice("AAPL");
        Mockito.verifyNoInteractions(finnhubClient);
    }

    @Test
    void shouldFallbackToSecondProviderOnRecoverableException() {
        var expectedPrice = createPriceDto(MarketDataProvider.FINNHUB);
        Mockito.when(alphavantageClient.getPrice("AAPL"))
                .thenThrow(new RecoverableProviderException("test"));
        Mockito.when(finnhubClient.getPrice("AAPL"))
                .thenReturn(expectedPrice);
        var actualPrice = fallbackClient.getPrice("AAPL");
        Assertions.assertEquals(expectedPrice, actualPrice);
        Mockito.verify(alphavantageClient, Mockito.times(1)).getPrice("AAPL");
        Mockito.verify(finnhubClient, Mockito.times(1)).getPrice("AAPL");
        InOrder inOrder = Mockito.inOrder(alphavantageClient, finnhubClient);
        inOrder.verify(alphavantageClient).getPrice("AAPL");
        inOrder.verify(finnhubClient).getPrice("AAPL");
    }

    @Test
    void shouldNotFallbackToSecondProviderOnNonRecoverableException() {
        Mockito.when(alphavantageClient.getPrice("AAPL"))
                .thenThrow(new NonRecoverableProviderException("test", new IllegalArgumentException("test")));
        Assertions.assertThrows(NonRecoverableProviderException.class, () -> fallbackClient.getPrice("AAPL"));
        Mockito.verify(alphavantageClient, Mockito.times(1)).getPrice("AAPL");
        Mockito.verifyNoInteractions(finnhubClient);
    }
    @Test
    void shouldThrowExceptionWhenAllProvidersFail() {
        Mockito.when(alphavantageClient.getPrice("AAPL"))
                .thenThrow(new RecoverableProviderException("test"));
        Mockito.when(finnhubClient.getPrice("AAPL"))
                .thenThrow(new RecoverableProviderException("test"));
        Assertions.assertThrows(NoAvailableMarketDataProviderException.class, () -> fallbackClient.getPrice("AAPL"));
        Mockito.verify(alphavantageClient, Mockito.times(1)).getPrice("AAPL");
        Mockito.verify(finnhubClient, Mockito.times(1)).getPrice("AAPL");
    }

    private PriceDto createPriceDto(MarketDataProvider provider) {
        return new PriceDto(
                "AAPL",
                new BigDecimal("150.00"),
                Currency.USD,
                provider,
                Instant.now()
        );
    }

}
