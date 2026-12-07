package com.investmenttracker.analyticsservice.client;

import com.investmenttracker.analyticsservice.dto.PriceDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
public class MarketClient {
    private final RestClient restClient;

    public MarketClient(@Qualifier("marketRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PriceDto getPrice(String ticker) {
        try {
            return restClient.get()
                    .uri("/prices/{ticker}", ticker)
                    .retrieve()
                    .body(PriceDto.class);
        } catch (RestClientException e) {
            var logBuilder = log.atError()
                    .addKeyValue("downStreamService", "market-data-service")
                    .addKeyValue("endpoint", "/prices/{ticker}")
                    .addKeyValue("ticker", ticker)
                    .addKeyValue("exceptionType", e.getClass().getSimpleName());
            if (e instanceof RestClientResponseException responseException) {
                logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
            }
            logBuilder.log("Failed to retrieve market price");
            throw e;
        }
    }
}
