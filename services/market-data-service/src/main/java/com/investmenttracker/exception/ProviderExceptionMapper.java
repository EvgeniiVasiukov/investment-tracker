package com.investmenttracker.exception;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

public class ProviderExceptionMapper {

    public MarketDataProviderException map(RestClientException exception) {
        if (exception instanceof RestClientResponseException e) {
            HttpStatusCode status = e.getStatusCode();
            if (status.is5xxServerError()) {
                return new RecoverableProviderException("Market data provider server error", e);
            }
            if (status.is4xxClientError()) {
                if (status.value() == 429) {
                    return new MarketDataProviderRateLimitException("Market data provider limit exceeded", e);
                }
                    return new NonRecoverableProviderException("Market data provider client error", e);

            }
        }
        return new MarketDataProviderException("Market data provider error", exception);
    }
}
