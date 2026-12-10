package com.investmenttracker.analyticsservice.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.investmenttracker.analyticsservice.dto.PortfolioPositionDto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;



public class PortfolioClientTest {
    private PortfolioClient portfolioClient;
    private WireMockServer wireMockServer;
    private static final String AUTHORIZATION_HEADER = "Bearer Test-Token";
    private static final int PAGE_SIZE = 20;

    @BeforeEach
    public void setUp() {
        wireMockServer = new WireMockServer(wireMockConfig().dynamicPort());
        wireMockServer.start();

        RestClient restClient = RestClient.builder()
                .baseUrl(wireMockServer.baseUrl())
                .build();
        portfolioClient = new PortfolioClient(restClient);
    }

    @AfterEach
    public void tearDown() {
        wireMockServer.stop();
    }

    @Test
    public void testSinglePagePortfolio() {
        wireMockServer.stubFor(get(urlPathEqualTo("/positions"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("size", equalTo("20"))
                .withQueryParam("sort", equalTo("id,asc"))
                .withHeader("Authorization", equalTo(AUTHORIZATION_HEADER))
                .willReturn(okJson("""
{
"content": [
                        {
                        "ticker": "AAPL",
                        "quantity": 1,
                        "averagePrice": 190,
                        "currency": "USD"
                        },
                        {
                        "ticker": "MSFT",
                        "quantity": 2,
                        "averagePrice": 340,
                        "currency": "USD"
                        } ],
                        "number": 0,
                        "size": 20,
                        "totalElements": 2,
                        "totalPages": 1
                        
}
""")));
        var result = portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER);
        assertThat(result).isNotNull();
        assertThat(result)
                .extracting(PortfolioPositionDto::ticker)
                .containsExactly("AAPL", "MSFT");
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/positions"))
                .withQueryParam("page", equalTo("0")));
    }

    @Test
    void testMultiplePagesPortfolio() {
        wireMockServer.stubFor(get(urlPathEqualTo("/positions"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("size", equalTo("20"))
                .withQueryParam("sort", equalTo("id,asc"))
                .withHeader("Authorization", equalTo(AUTHORIZATION_HEADER))
                .willReturn(okJson(generatePortfolioJson(1, 20, 0, 21, 2))));
        wireMockServer.stubFor(get(urlPathEqualTo("/positions"))
                .withQueryParam("page", equalTo("1"))
                .withQueryParam("size", equalTo("20"))
                .withQueryParam("sort", equalTo("id,asc"))
                .withHeader("Authorization", equalTo(AUTHORIZATION_HEADER))
                .willReturn(okJson(generatePortfolioJson(21, 21, 1, 21, 2))));
        var result = portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER);
        assertThat(result).isNotNull();
        List<String> expectedTickers = IntStream.rangeClosed(1,21).mapToObj(i -> "TICKER" + i).collect(Collectors.toList());
        assertThat(result)
                .extracting(PortfolioPositionDto::ticker)
                .containsExactlyElementsOf(expectedTickers);
        wireMockServer.verify(2, getRequestedFor(urlPathEqualTo("/positions")));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/positions")).withQueryParam("page", equalTo("0")));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/positions")).withQueryParam("page", equalTo("1")));
    }

    @Test
    void testEmptyPortfolio() {
        wireMockServer.stubFor(get(urlPathEqualTo("/positions"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("size", equalTo("20"))
                .withQueryParam("sort", equalTo("id,asc"))
                .withHeader("Authorization", equalTo(AUTHORIZATION_HEADER))
                .willReturn(okJson(generatePortfolioJson(1, 0, 0, 0, 0))));
        var result = portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER);
        assertThat(result).isEmpty();
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/positions")));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/positions")).withQueryParam("page", equalTo("0")));
    }

    @Test
    void shouldThrowExceptionWhenSecondPageRetrievalFails() {
        wireMockServer.stubFor(get(urlPathEqualTo("/positions"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("size", equalTo("20"))
                .withQueryParam("sort", equalTo("id,asc"))
                .withHeader("Authorization", equalTo(AUTHORIZATION_HEADER))
                .willReturn(okJson(generatePortfolioJson(1, 20, 0, 21, 2))));
        wireMockServer.stubFor(get(urlPathEqualTo("/positions"))
                .withQueryParam("page", equalTo("1"))
                .withQueryParam("size", equalTo("20"))
                .withQueryParam("sort", equalTo("id,asc"))
                .withHeader("Authorization", equalTo(AUTHORIZATION_HEADER))
                .willReturn(serverError()));

        Assertions.assertThrows(HttpServerErrorException.InternalServerError.class, () -> portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER));
        wireMockServer.verify(2, getRequestedFor(urlPathEqualTo("/positions")));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/positions")).withQueryParam("page", equalTo("0")));
        wireMockServer.verify(1, getRequestedFor(urlPathEqualTo("/positions")).withQueryParam("page", equalTo("1")));
    }

    private String generatePositionsJson(int from, int to) {
        return   IntStream.rangeClosed(from, to)
                .mapToObj(i -> """
                {
                "ticker": "TICKER%d",
                "quantity": 1,
                "averagePrice": 100,
                "currency": "USD"
                }
                """.formatted(i)).collect(Collectors.joining(","));
    }

    private String generatePortfolioJson(int from, int to, int page, int totalElements, int totalPages) {
        return """
                {
                "content": [%s],
                "number": %d,
                "size": %d,
                "totalElements": %d,
                "totalPages": %d
                }
                """.formatted(generatePositionsJson(from, to), page, PAGE_SIZE, totalElements, totalPages);
    }
}
