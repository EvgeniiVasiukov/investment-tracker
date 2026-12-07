package com.investmenttracker.analyticsservice.client;

import com.investmenttracker.analyticsservice.dto.CreditResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Optional;

@Slf4j
@Component
public class CreditClient {
    private final RestClient restClient;

    public CreditClient(@Qualifier("creditRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public Optional<CreditResponse> getCredit(String authorizationHeader) {
        try {
            CreditResponse response = restClient.get()
                    .uri("/credits/me")
                    .header("Authorization", authorizationHeader)
                    .retrieve()
                    .body(CreditResponse.class);
            if (response == null) {
                throw new RestClientException("Credit Service returned an empty response body");
            }
            return Optional.of(response);
        } catch (HttpClientErrorException.NotFound e) {
            log.atDebug()
                    .addKeyValue("downStreamService", "credit-service")
                    .addKeyValue("endpoint", "/credits/me")
                    .addKeyValue("httpStatus", e.getStatusCode().value())
                    .log("No credit found for user");
            return Optional.empty();
        } catch (RestClientException e) {
            var logBuilder = log.atError()
                    .addKeyValue("downStreamService", "credit-service")
                    .addKeyValue("endpoint", "/credits/me")
                    .addKeyValue("exceptionType", e.getClass().getSimpleName());
            if (e instanceof RestClientResponseException responseException) {
                logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
            }
            logBuilder.log("Failed to retrieve credit");
            throw e;
        }
    }
}
