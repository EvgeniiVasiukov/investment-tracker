package com.investmenttracker.client;

import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.exception.MarketDataProviderException;
import com.investmenttracker.exception.MarketDataProviderRateLimitException;
import com.investmenttracker.exception.NoAvailableMarketDataProviderException;
import com.investmenttracker.exception.RecoverableProviderException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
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

    public FallbackMarketDataClient(List<ProviderMarketDataClient> clients) {
        this.clients = clients;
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
            } catch (RecoverableProviderException e) {
                logProviderFailure(client, ticker, e);

                if (i + 1 < clients.size()) {
                    log.atWarn()
                            .addKeyValue("provider", client.getMarketDataProvider())
                            .addKeyValue("ticker", ticker)
                            .addKeyValue("operation", "getPrice")
                            .addKeyValue("nextProvider", clients.get(i + 1).getMarketDataProvider())
                            .addKeyValue("fallbackReason", resolveErrorType(e))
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
                .addKeyValue("exceptionType", e.getClass().getSimpleName())
                .addKeyValue("errorType", resolveErrorType(e));
      if (e.getCause() instanceof RestClientResponseException restClientResponseException) {
          logBuilder.addKeyValue("httpStatus", restClientResponseException.getStatusCode().value());
      }
                logBuilder.log("Failed to retrieve market price");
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
    private String resolveErrorType(MarketDataProviderException exception) {
        if (exception instanceof MarketDataProviderRateLimitException) {
            return "RATE_LIMIT_EXCEEDED";
        }
        var cause = exception.getCause();
        if (cause instanceof RestClientResponseException responseException) {
            if (responseException.getStatusCode().value() == 429) {
                return "RATE_LIMIT_EXCEEDED";
            }
            return "HTTP_ERROR";
        }
        else if (cause instanceof ResourceAccessException) {
            return isTimeout(cause) ? "TIMEOUT"
                    : "COMMUNICATION_ERROR";
        }
        else if (cause instanceof RestClientException) {
            return "CLIENT_ERROR";
        }
        return "PROVIDER_ERROR";
    }
}
