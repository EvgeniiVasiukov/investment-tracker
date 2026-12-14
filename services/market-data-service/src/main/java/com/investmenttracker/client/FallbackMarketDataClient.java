package com.investmenttracker.client;

import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.exception.MarketDataProviderException;
import com.investmenttracker.exception.MarketDataProviderRateLimitException;
import com.investmenttracker.exception.NoAvailableMarketDataProviderException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;

@Slf4j
@Component
@Primary
public class FallbackMarketDataClient implements MarketDataClient {
    private final List<ProviderMarketDataClient> clients;

    public FallbackMarketDataClient(@Qualifier("alphaVantageMarketClient") ProviderMarketDataClient alphaVantageMarketClient,
                                    @Qualifier("finnhubMarketClient") ProviderMarketDataClient finnhubMarketClient) {
        this.clients = List.of(alphaVantageMarketClient, finnhubMarketClient);
    }

    @Override
    public PriceDto getPrice(String ticker) {
        for (int i = 0; i < clients.size(); i++) {
            ProviderMarketDataClient client = clients.get(i);
            try {
                log.atDebug()
                        .addKeyValue("provider", client.getMarketDataProvider())
                        .addKeyValue("ticker", ticker)
                        .addKeyValue("operation", "getPrice")
                        .log("Sending request to market data provider");
                var price = client.getPrice(ticker);
                log.atDebug()
                        .addKeyValue("provider", client.getMarketDataProvider())
                        .addKeyValue("ticker", ticker)
                        .addKeyValue("operation", "getPrice")
                        .log("Successfully retrieved data from market data provider");
                return price;
            } catch (MarketDataProviderRateLimitException e) {
                log.atWarn()
                        .addKeyValue("provider", client.getMarketDataProvider())
                        .addKeyValue("ticker", ticker)
                        .addKeyValue("operation", "getPrice")
                        .addKeyValue("exceptionType", e.getClass().getSimpleName())
                        .addKeyValue("errorType", "RATE_LIMIT_EXCEEDED")
                        .log("Market data provider rate limit exceeded");

                if (i + 1 < clients.size()) {
                    log.atWarn()
                            .addKeyValue("provider", client.getMarketDataProvider())
                            .addKeyValue("ticker", ticker)
                            .addKeyValue("operation", "getPrice")
                            .addKeyValue("nextProvider", clients.get(i + 1).getMarketDataProvider())
                            .addKeyValue("fallbackReason", "RATE_LIMIT_EXCEEDED")
                            .log("Switching to next market data provider");
                }

            } catch (MarketDataProviderException e) {
                logProviderFailure(client, ticker, e);
                throw e;
            }
        }
        log.atError()
                .addKeyValue("ticker", ticker)
                .addKeyValue("operation", "getPrice")
                .addKeyValue("providerCount", clients.size())
                .addKeyValue("errorType", "ALL_PROVIDERS_UNAVAILABLE")
                .log("All market data providers are unavailable");
        throw new NoAvailableMarketDataProviderException("All market data provider rate limit exceeded");
    }

    private void logProviderFailure(ProviderMarketDataClient provider, String ticker, MarketDataProviderException e) {
        var logBuilder = log.atWarn()
                .addKeyValue("provider", provider.getMarketDataProvider())
                .addKeyValue("ticker", ticker)
                .addKeyValue("operation", "getPrice")
                .addKeyValue("exceptionType", e.getClass().getSimpleName());
        var cause = e.getCause();
        if (cause instanceof RestClientResponseException responseException) {
            logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
            if (responseException.getStatusCode().value() == 429) {
                logBuilder.addKeyValue("errorType", "RATE_LIMIT_EXCEEDED");
            }
            else {
                logBuilder.addKeyValue("errorType", "HTTP_ERROR");
            }
        }
        else if (cause instanceof ResourceAccessException) {
            logBuilder.addKeyValue("errorType", isTimeout(cause) ? "TIMEOUT" : "COMMUNICATION_ERROR");

        }
        else if (cause instanceof RestClientException) {
            logBuilder.addKeyValue("errorType", "CLIENT_ERROR");
        }
        else if (cause == null) {
            logBuilder.addKeyValue("errorType", "INVALID_RESPONSE");
        }
        else {
            logBuilder.addKeyValue("errorType", "PROVIDER_ERROR");
        }
        logBuilder.log("Failed to retrieve market price");
    }

    private void logProviderRequest(ProviderMarketDataClient provider, String ticker) {

    }

    private boolean isTimeout(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof SocketTimeoutException ||
            current instanceof HttpTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
