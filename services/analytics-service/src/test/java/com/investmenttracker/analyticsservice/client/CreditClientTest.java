package com.investmenttracker.analyticsservice.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.http.Fault;
import com.investmenttracker.analyticsservice.dto.CreditStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CreditClientTest {
    private WireMockServer wireMockServer;
    private CreditClient creditClient;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(wireMockConfig().dynamicPort());
        wireMockServer.start();
        RestClient restclient = RestClient.builder()
                .baseUrl(wireMockServer.baseUrl())
                .build();
        creditClient = new CreditClient(restclient);
    }
    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void shouldReturnCreditWhenCreditExists() {
        wireMockServer.stubFor(
                get(urlEqualTo("/credits/me"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                .withHeader("Content-Type", "application/json")
                                        .withBody("""
                                                {
                                                "id": 1,
                                                "bankName": "TestBank",
                                                "principalAmount": 10000.00,
                                                "annualInterestRate": 5.00,
                                                "termMonths": 12,
                                                "monthlyPayment": 826.07,
                                                "startDate": "2026-12-03",
                                                "status": "ACTIVE",
                                                "createdAt": "2026-12-03T10:00:00",
                                                "updatedAr": "2026-12-03T10:00:00"
                                                }
                                                """)
                        )
        );

        var result = creditClient.getCredit("Bearer Test-Token");
        assertThat(result).isPresent();
        var credit = result.orElseThrow();

        assertThat(credit.bankName()).isEqualTo("TestBank");
        assertThat(credit.principalAmount()).isEqualByComparingTo("10000.00");
        assertThat(credit.annualInterestRate()).isEqualByComparingTo("5.00");
        assertThat(credit.termMonths()).isEqualTo(12);
        assertThat(credit.monthlyPayment()).isEqualByComparingTo("826.07");
        assertThat(credit.startDate()).isEqualTo("2026-12-03");
        assertThat(credit.status()).isEqualByComparingTo(CreditStatus.ACTIVE);


    }
    @Test
    void shouldReturnEmptyWhenCreditDoesNotExist() {
        wireMockServer.stubFor(get(urlEqualTo("/credits/me"))
                .willReturn(aResponse().withStatus(404)));
        var result = creditClient.getCredit("Bearer Test-Token");
        assertThat(result).isEmpty();
    }

    @Test
    void shouldThrowExceptionWhenCreditServiceReturnsServerError()  {
        wireMockServer.stubFor(get(urlEqualTo("/credits/me"))
                .willReturn(aResponse().withStatus(500)));
        assertThatThrownBy(()->creditClient.getCredit("Bearer Test-Token"))
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }
    @Test
    void shouldThrowExceptionWhenCreditServiceIsUnavailable() {
        wireMockServer.stubFor(get(urlEqualTo("/credits/me"))
                .willReturn(aResponse().withFault(Fault.EMPTY_RESPONSE)));

        assertThatThrownBy(()->creditClient.getCredit("Bearer Test-Token"))
                .isInstanceOf(ResourceAccessException.class);
    }
}
