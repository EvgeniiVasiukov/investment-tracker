package com.investmenttracker.analyticsservice.client;

import com.investmenttracker.analyticsservice.dto.CreditResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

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
            return Optional.of(response);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
