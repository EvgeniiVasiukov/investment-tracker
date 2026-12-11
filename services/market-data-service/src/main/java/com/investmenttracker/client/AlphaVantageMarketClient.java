package com.investmenttracker.client;

import com.investmenttracker.client.dto.AlphaVantageGlobalQuote;
import com.investmenttracker.client.dto.AlphaVantageGlobalQuoteResponse;
import com.investmenttracker.config.AlphaVantageProperties;
import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.exception.MarketDataProviderException;
import com.investmenttracker.exception.MarketDataProviderRateLimitException;
import com.investmenttracker.model.Currency;
import com.investmenttracker.model.MarketDataProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;

@Component("alphaVantageMarketClient")
@Slf4j
public class AlphaVantageMarketClient implements ProviderMarketDataClient {
    private final AlphaVantageProperties properties;
    private final RestClient restClient;

    public AlphaVantageMarketClient(AlphaVantageProperties properties,
                                    @Qualifier("alphaVantageRestClient") RestClient restClient) {
        this.properties = properties;
        this.restClient = restClient;
    }

    @Override
    public PriceDto getPrice(String ticker) {
       try {
           log.atDebug()
                   .addKeyValue("ticker", ticker)
                   .addKeyValue("provider", MarketDataProvider.ALPHA_VANTAGE)
                   .addKeyValue("operation", "getPrice")
                   .log("Sending request to market data provider");
           AlphaVantageGlobalQuoteResponse response = restClient.get()
               .uri(uriBuilder -> uriBuilder
                       .path("/query")
                       .queryParam("function", "GLOBAL_QUOTE")
                       .queryParam("symbol", ticker)
                       .queryParam("apikey", properties.getApiKey())
                       .build())
               .retrieve()
               .body(AlphaVantageGlobalQuoteResponse.class);
           validateResponse(response);
           log.atDebug()
                   .addKeyValue("provider", MarketDataProvider.ALPHA_VANTAGE)
                   .addKeyValue("ticker", ticker)
                   .addKeyValue("operation", "getPrice")
                   .log("Successfully retrieved market price");
           return toPriceDto(response);
       } catch (RestClientException e) {
           var logBuilder = log.atWarn()
                   .addKeyValue("provider", MarketDataProvider.ALPHA_VANTAGE)
                   .addKeyValue("ticker", ticker)
                   .addKeyValue("operation", "getPrice")
                   .addKeyValue("exceptionType", e.getClass().getSimpleName());
           if (e instanceof RestClientResponseException responseException) {
               logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
               if (responseException.getStatusCode().value() == 429) {
                   logBuilder.addKeyValue("errorType", "RATE_LIMIT_EXCEEDED");
               }
               else {
                   logBuilder.addKeyValue("errorType", "HTTP_ERROR");
               }
           } else if (e instanceof ResourceAccessException) {
               logBuilder.addKeyValue("errorType", "COMMUNICATION_ERROR");
           } else {
               logBuilder.addKeyValue("errorType", "CLIENT_ERROR");
           }
           logBuilder.log("Failed to retrieve market price");
           throw new MarketDataProviderException("Failed to retrieve data from Alpha Vantage API", e);
       }

    }

    @Override
    public MarketDataProvider getMarketDataProvider() {
        return MarketDataProvider.ALPHA_VANTAGE;
    }

    private PriceDto toPriceDto(AlphaVantageGlobalQuoteResponse response) {
        return  new PriceDto(
                response.globalQuote().symbol(),
                response.globalQuote().currentPrice(),
                Currency.USD,
                MarketDataProvider.ALPHA_VANTAGE,
                Instant.now());
    }
    private void validateResponse(AlphaVantageGlobalQuoteResponse response) throws MarketDataProviderException {
        if (response == null) {
            log.warn("Received null response from alpha vantage API");
            throw new MarketDataProviderException("Received empty response from Alpha Vantage API");
        }
        if (response.information() != null) {
            log.warn("Provider rate limit exceeded from alpha vantage API");
            throw new MarketDataProviderRateLimitException("Alpha Vantage daily request limit exceeded");
        }
        AlphaVantageGlobalQuote quote = response.globalQuote();
        if (quote == null
        || quote.symbol() == null || quote.currentPrice() == null) {
            throw new MarketDataProviderException("Received invalid response from Alpha Vantage");
        }
    }
}
