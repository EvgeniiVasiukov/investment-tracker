package com.investmenttracker.analyticsservice.client;

import com.investmenttracker.analyticsservice.dto.PortfolioPositionDto;
import com.investmenttracker.analyticsservice.dto.PortfolioPositionsPageDto;
import com.investmenttracker.analyticsservice.dto.TransactionPageDto;
import com.investmenttracker.analyticsservice.dto.TransactionSummaryDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class PortfolioClient {
    private static final int PAGE_SIZE = 20;
    private final RestClient restClient;

    public PortfolioClient(@Qualifier("portfolioRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PortfolioPositionsPageDto getPortfolioPositions(String authorizationHeader, int page, int size) {
       try {
           var response =  restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/positions")
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .queryParam("sort", "id,asc")
                        .build())
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(PortfolioPositionsPageDto.class);
           validatePageResponse(response, page);
           return response;
       } catch (RestClientException e) {
           var logBuilder = log.atError()
                   .addKeyValue("downStreamService", "portfolio-service")
                   .addKeyValue("endpoint", "/positions")
                   .addKeyValue("page", page)
                   .addKeyValue("size", size)
                   .addKeyValue("exceptionType", e.getClass().getSimpleName());
           if (e instanceof RestClientResponseException responseException) {
               logBuilder.addKeyValue("httpStatus", responseException.getStatusCode().value());
           }
                   logBuilder.log("Failed to retrieve portfolio positions");
           throw e;
       }
    }

    public List<PortfolioPositionDto> getAllPortfolioPositions(String authorizationHeader) {
        List<PortfolioPositionDto> positions = new ArrayList<>();
        int page = 0;
        PortfolioPositionsPageDto response;

        do {
            response = getPortfolioPositions(authorizationHeader, page, PAGE_SIZE);
            positions.addAll(response.content());
            page++;
        } while (page < response.totalPages());
        if (positions.size() != response.totalElements()) {
            throw new RestClientException(
                    "Aggregated position count does not match expected number of elements: exected %d, actual %d"
                            .formatted(response.totalElements(), positions.size()));
        }
        return positions;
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

    private void validatePageResponse(PortfolioPositionsPageDto response, int requestedPage) {
        if (response == null) {
            throw new RestClientException("Portfolion positions returned a null page response");
        }
        if (response.content() == null) {
            throw new RestClientException("Portfolio service returned null page content");
        }
        if (response.number() != requestedPage) {
            throw new RestClientException("Portfolio service returned a different page number");
        }
        if (response.totalPages() < 0) {
            throw new RestClientException("Portfolio service returned a negative number of pages");
        }
    }

}
