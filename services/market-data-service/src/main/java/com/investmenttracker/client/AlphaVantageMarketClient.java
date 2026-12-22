package com.investmenttracker.client;

import com.investmenttracker.client.dto.AlphaVantageGlobalQuote;
import com.investmenttracker.client.dto.AlphaVantageGlobalQuoteResponse;
import com.investmenttracker.config.AlphaVantageProperties;
import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.exception.MarketDataProviderException;
import com.investmenttracker.exception.MarketDataProviderRateLimitException;
import com.investmenttracker.exception.ProviderExceptionMapper;
import com.investmenttracker.exception.RecoverableProviderException;
import com.investmenttracker.model.Currency;
import com.investmenttracker.model.MarketDataProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.Locale;

@Component("alphaVantageMarketClient")
@Order(1)
public class AlphaVantageMarketClient implements ProviderMarketDataClient {
    private final AlphaVantageProperties properties;
    private final RestClient restClient;
    private final ProviderExceptionMapper exceptionMapper;

    public AlphaVantageMarketClient(AlphaVantageProperties properties,
                                    @Qualifier("alphaVantageRestClient") RestClient restClient,
                                    ProviderExceptionMapper exceptionMapper) {
        this.properties = properties;
        this.restClient = restClient;
        this.exceptionMapper = exceptionMapper;
    }

    @Override
    public PriceDto getPrice(String ticker) {
       try {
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
           return toPriceDto(response);
       } catch (RestClientException e) {
           throw exceptionMapper.map(e);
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
            throw new RecoverableProviderException("Received empty response from Alpha Vantage API");
        }
        if (isRateLimitMessage(response.information()) || isRateLimitMessage(response.note())) {
            throw new MarketDataProviderRateLimitException("Alpha Vantage request limit exceeded");
        }
        AlphaVantageGlobalQuote quote = response.globalQuote();
        if (quote == null
        || quote.symbol() == null || quote.currentPrice() == null) {
            throw new RecoverableProviderException("Received invalid response from Alpha Vantage");
        }

    }

    private boolean isRateLimitMessage(String message) {
        if (message == null)
            return false;
        String normalizedMessage = message.toLowerCase(Locale.ROOT);
        return normalizedMessage.contains("rate limit")
                || normalizedMessage.contains("api call frequency")
                || normalizedMessage.contains("too many requests");
    }
}
