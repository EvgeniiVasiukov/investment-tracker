package com.investmenttracker.exception;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

@Component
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
        if (exception instanceof ResourceAccessException && isRecoverableNetworkFailure(exception)) {
            return new RecoverableProviderException("Market data provider network failure", exception);
        }
        return new MarketDataProviderException("Market data provider error", exception);
    }

    private boolean isRecoverableNetworkFailure(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof SocketTimeoutException ||
                    current instanceof HttpTimeoutException
            || current instanceof SocketException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
