package com.investmenttracker.analyticsservice.client;

import com.investmenttracker.analyticsservice.dto.PortfolioPositionsPageDto;
import com.investmenttracker.analyticsservice.dto.TransactionPageDto;
import com.investmenttracker.analyticsservice.dto.TransactionSummaryDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
public class PortfolioClient {
    private final RestClient restClient;

    public PortfolioClient(@Qualifier("portfolioRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PortfolioPositionsPageDto getPortfolioPositions(String authorizationHeader) {
       try {
           return restClient.get()
                .uri("/positions")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(PortfolioPositionsPageDto.class);
       } catch (RestClientException e) {
           var logBuilder = log.atError()
                   .addKeyValue("downStreamService", "portfolio-service")
                   .addKeyValue("endpoint", "/positions")
                   .addKeyValue("exceptionType", e.getClass().getSimpleName());
           if (e instanceof RestClientResponseException responseException) {
               logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
           }
                   logBuilder.log("Failed to retrieve portfolio positions");
           throw e;
       }
    }
    public TransactionPageDto getTransactions(String authorizationHeader) {
        try {
            return restClient.get()
                    .uri("/transactions")
                    .header("Authorization", authorizationHeader)
                    .retrieve()
                    .body(TransactionPageDto.class);
        } catch (RestClientException e) {
            var logBuilder = log.atError()
                    .addKeyValue("downStreamService", "portfolio-service")
                    .addKeyValue("endpoint", "/transactions")
                    .addKeyValue("exceptionType", e.getClass().getSimpleName());
            if (e instanceof RestClientResponseException responseException) {
                logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
            }
                    logBuilder.log("Failed to retrieve transactions");
            throw e;
        }
    }
    public TransactionSummaryDto getTransactionSummary(String authorizationHeader) {
        try {
            return restClient.get()
                    .uri("/transactions/summary")
                    .header("Authorization", authorizationHeader)
                    .retrieve()
                    .body(TransactionSummaryDto.class);
        } catch (RestClientException e) {
            var logBuilder = log.atError()
                    .addKeyValue("downStreamService", "portfolio-service")
                    .addKeyValue("endpoint", "/transactions/summary")
                    .addKeyValue("exceptionType", e.getClass().getSimpleName());
            if (e instanceof RestClientResponseException responseException) {
                logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
            }
                    logBuilder.log("Failed to retrieve transaction summary");
            throw e;
        }
    }

}
