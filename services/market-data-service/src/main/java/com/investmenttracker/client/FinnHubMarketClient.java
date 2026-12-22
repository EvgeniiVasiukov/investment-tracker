package com.investmenttracker.client;

import com.investmenttracker.client.dto.FinnHubResponse;
import com.investmenttracker.config.FinnHubProperties;
import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.exception.MarketDataProviderException;
import com.investmenttracker.exception.ProviderExceptionMapper;
import com.investmenttracker.exception.RecoverableProviderException;
import com.investmenttracker.model.Currency;
import com.investmenttracker.model.MarketDataProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;

@Component("finnhubMarketClient")
@Order(2)
public class FinnHubMarketClient implements ProviderMarketDataClient {
    private final FinnHubProperties properties;
    private final RestClient restClient;
    private final ProviderExceptionMapper exceptionMapper;

    public FinnHubMarketClient(FinnHubProperties properties,
                               @Qualifier("finnhubRestClient") RestClient restClient,
                               ProviderExceptionMapper exceptionMapper) {
        this.properties = properties;
        this.restClient = restClient;
        this.exceptionMapper = exceptionMapper;
    }

    @Override
    public PriceDto getPrice(String ticker) {
        try {
            FinnHubResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/quote")
                            .queryParam("symbol",ticker)
                            .queryParam("token", properties.getApiKey())
                            .build())
                    .retrieve()
                    .body(FinnHubResponse.class);
            validateResponse(response);
            return toPriceDto(response, ticker);
        } catch (RestClientException e) {
            throw exceptionMapper.map(e);
        }
    }

    @Override
    public MarketDataProvider getMarketDataProvider() {
        return MarketDataProvider.FINNHUB;
    }

    private void validateResponse(FinnHubResponse response) {
        if (response == null || response.currentPrice() == null) {
            throw new RecoverableProviderException("Received invalid response from FinnHub API");
        }
        if (response.currentPrice().signum() <= 0) {
            throw new RecoverableProviderException("Received invalid price from FinnHub API");
        }
    }

    private PriceDto toPriceDto(FinnHubResponse response, String ticker) {
        return  new PriceDto(
                ticker,
                response.currentPrice(),
                Currency.USD,
                MarketDataProvider.FINNHUB,
                Instant.now());
    }
}
