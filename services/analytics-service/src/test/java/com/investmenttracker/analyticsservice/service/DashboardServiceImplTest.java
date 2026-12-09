package com.investmenttracker.analyticsservice.service;

import com.investmenttracker.analyticsservice.calculator.*;
import com.investmenttracker.analyticsservice.client.CreditClient;
import com.investmenttracker.analyticsservice.client.MarketClient;
import com.investmenttracker.analyticsservice.client.PortfolioClient;
import com.investmenttracker.analyticsservice.dto.*;
import com.investmenttracker.analyticsservice.mapper.CreditSnapshotMapper;
import com.investmenttracker.analyticsservice.mapper.PortfolioSnapshotMapper;
import com.investmenttracker.analyticsservice.model.CreditSnapshot;
import com.investmenttracker.analyticsservice.model.PortfolioSnapshotPosition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;


import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;
import static org.hibernate.validator.internal.util.Contracts.assertNotNull;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DashboardServiceImplTest {
    private static final String AUTHORIZATION_HEADER = "Bearer test-token";
    public static final Currency USD = Currency.getInstance("USD");
    @Mock
    private PortfolioClient portfolioClient;
    @Mock
    private CreditClient creditClient;
    @Mock
    private MarketClient marketClient;
    @Mock
    private PortfolioSnapshotMapper portfolioSnapshotMapper;
    @Mock
    private CreditSnapshotMapper creditSnapshotMapper;
    @Mock
    private PortfolioValueCalculator portfolioValueCalculator;
    @Mock
    private InvestedAmountCalculator investedAmountCalculator;
    @Mock
    private ProfitLossCalculator profitLossCalculator;
    @Mock
    private RemainingCreditCalculator remainingCreditCalculator;
    @Mock
    private NetWorthCalculator netWorthCalculator;
    @Mock
    private TotalProfitLossCalculator totalProfitLossCalculator;

    @InjectMocks
    private DashboardServiceImpl dashboardService;

    @Test
    void shouldBuildDashboard() {
        PortfolioPositionDto position = mock(PortfolioPositionDto.class);
        PriceDto price = mock(PriceDto.class);
        CreditResponse creditResponse = mock(CreditResponse.class);

        TransactionSummaryDto transactionSummary =
                new TransactionSummaryDto(new BigDecimal("25"), 3);

        PortfolioSnapshotPosition portfolioSnapshot =
                new PortfolioSnapshotPosition(
                        "NVDA",
                        new BigDecimal("2"),
                        new BigDecimal("120"),
                        new BigDecimal("100"),
                        USD
                );

        CreditSnapshot creditSnapshot =
                new CreditSnapshot(
                        new BigDecimal("3000"),
                        CreditStatus.ACTIVE
                );

        List<PortfolioPositionDto> positions = List.of(position);
        List<PortfolioSnapshotPosition> snapshots =
                List.of(portfolioSnapshot);

        when(position.ticker()).thenReturn("NVDA");

        when(portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER))
                .thenReturn(positions);

        when(marketClient.getPrice("NVDA"))
                .thenReturn(price);

        when(portfolioSnapshotMapper.toPortfolioSnapshotPosition(
                position,
                price
        )).thenReturn(portfolioSnapshot);

        when(portfolioValueCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("240"));

        when(investedAmountCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("200"));

        when(profitLossCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("40"));

        when(portfolioClient.getTransactionSummary(AUTHORIZATION_HEADER))
                .thenReturn(transactionSummary);

        when(totalProfitLossCalculator.calculate(
                new BigDecimal("40"),
                new BigDecimal("25")
        )).thenReturn(new BigDecimal("65"));

        when(creditClient.getCredit(AUTHORIZATION_HEADER))
                .thenReturn(Optional.of(creditResponse));

        when(creditSnapshotMapper.toCreditSnapshot(creditResponse))
                .thenReturn(creditSnapshot);

        when(remainingCreditCalculator.calculate(creditSnapshot))
                .thenReturn(new BigDecimal("3000"));

        when(netWorthCalculator.calculate(
                new BigDecimal("240"),
                new BigDecimal("3000")
        )).thenReturn(new BigDecimal("-2760"));

        DashboardDto result =
                dashboardService.getDashboard(AUTHORIZATION_HEADER);

        assertNotNull(result);

        assertBigDecimalEquals(
                "240",
                result.totalPortfolioValue().amount()
        );

        assertEquals(
                USD,
                result.totalPortfolioValue().currency()
        );

        assertBigDecimalEquals(
                "200",
                result.totalInvestedAmount().amount()
        );

        assertBigDecimalEquals(
                "40",
                result.unrealizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "3000",
                result.remainingCreditBalance().amount()
        );

        assertBigDecimalEquals(
                "-2760",
                result.netWorth().amount()
        );

        assertBigDecimalEquals(
                "25",
                result.realizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "65",
                result.totalProfitLoss().amount()
        );

        assertNotNull(result.calculatedAt());

        verify(portfolioClient)
                .getAllPortfolioPositions(AUTHORIZATION_HEADER);

        verify(portfolioClient)
                .getTransactionSummary(AUTHORIZATION_HEADER);

        verify(marketClient)
                .getPrice("NVDA");

        verify(creditClient)
                .getCredit(AUTHORIZATION_HEADER);
    }
    @Test
    void shouldBuildDashboardForEmptyPortfolio() {
        CreditResponse creditResponse = mock(CreditResponse.class);

        TransactionSummaryDto transactionSummary =
                new TransactionSummaryDto(BigDecimal.ZERO, 0);

        CreditSnapshot creditSnapshot =
                new CreditSnapshot(
                        new BigDecimal("3000"),
                        CreditStatus.ACTIVE
                );

        List<PortfolioSnapshotPosition> emptySnapshot = List.of();

        when(portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER))
                .thenReturn(List.of());

        when(portfolioValueCalculator.calculate(emptySnapshot))
                .thenReturn(BigDecimal.ZERO);

        when(investedAmountCalculator.calculate(emptySnapshot))
                .thenReturn(BigDecimal.ZERO);

        when(profitLossCalculator.calculate(emptySnapshot))
                .thenReturn(BigDecimal.ZERO);

        when(portfolioClient.getTransactionSummary(AUTHORIZATION_HEADER))
                .thenReturn(transactionSummary);

        when(totalProfitLossCalculator.calculate(
                BigDecimal.ZERO,
                BigDecimal.ZERO
        )).thenReturn(BigDecimal.ZERO);

        when(creditClient.getCredit(AUTHORIZATION_HEADER))
                .thenReturn(Optional.of(creditResponse));

        when(creditSnapshotMapper.toCreditSnapshot(creditResponse))
                .thenReturn(creditSnapshot);

        when(remainingCreditCalculator.calculate(creditSnapshot))
                .thenReturn(new BigDecimal("3000"));

        when(netWorthCalculator.calculate(
                BigDecimal.ZERO,
                new BigDecimal("3000")
        )).thenReturn(new BigDecimal("-3000"));

        DashboardDto result =
                dashboardService.getDashboard(AUTHORIZATION_HEADER);

        assertBigDecimalEquals(
                "0",
                result.totalPortfolioValue().amount()
        );

        assertBigDecimalEquals(
                "0",
                result.totalInvestedAmount().amount()
        );

        assertBigDecimalEquals(
                "0",
                result.unrealizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "0",
                result.realizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "0",
                result.totalProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "3000",
                result.remainingCreditBalance().amount()
        );

        assertBigDecimalEquals(
                "-3000",
                result.netWorth().amount()
        );

        assertNull(result.totalPortfolioValue().currency());
        assertNull(result.totalInvestedAmount().currency());
        assertNull(result.unrealizedProfitLoss().currency());
        assertNull(result.realizedProfitLoss().currency());
        assertNull(result.totalProfitLoss().currency());
        assertNull(result.remainingCreditBalance().currency());
        assertNull(result.netWorth().currency());

        verify(portfolioClient)
                .getAllPortfolioPositions(AUTHORIZATION_HEADER);

        verify(portfolioClient)
                .getTransactionSummary(AUTHORIZATION_HEADER);

        verify(marketClient, never()).getPrice(anyString());
    }

    @Test
    void shouldBuildDashboardWhenUserHasNoCredit() {
        PortfolioPositionDto position = mock(PortfolioPositionDto.class);
        PriceDto price = mock(PriceDto.class);

        TransactionSummaryDto transactionSummary =
                new TransactionSummaryDto(new BigDecimal("50"), 4);

        PortfolioSnapshotPosition portfolioSnapshot =
                new PortfolioSnapshotPosition(
                        "MSFT",
                        new BigDecimal("2"),
                        new BigDecimal("500"),
                        new BigDecimal("400"),
                        USD
                );

        List<PortfolioSnapshotPosition> snapshots =
                List.of(portfolioSnapshot);

        when(position.ticker()).thenReturn("MSFT");

        when(portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER))
                .thenReturn(List.of(position));

        when(marketClient.getPrice("MSFT"))
                .thenReturn(price);

        when(portfolioSnapshotMapper.toPortfolioSnapshotPosition(
                position,
                price
        )).thenReturn(portfolioSnapshot);

        when(portfolioValueCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("1000"));

        when(investedAmountCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("800"));

        when(profitLossCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("200"));

        when(portfolioClient.getTransactionSummary(AUTHORIZATION_HEADER))
                .thenReturn(transactionSummary);

        when(totalProfitLossCalculator.calculate(
                new BigDecimal("200"),
                new BigDecimal("50")
        )).thenReturn(new BigDecimal("250"));

        when(creditClient.getCredit(AUTHORIZATION_HEADER))
                .thenReturn(Optional.empty());

        when(netWorthCalculator.calculate(
                new BigDecimal("1000"),
                BigDecimal.ZERO
        )).thenReturn(new BigDecimal("1000"));

        DashboardDto result =
                dashboardService.getDashboard(AUTHORIZATION_HEADER);

        assertBigDecimalEquals(
                "1000",
                result.totalPortfolioValue().amount()
        );

        assertBigDecimalEquals(
                "800",
                result.totalInvestedAmount().amount()
        );

        assertBigDecimalEquals(
                "200",
                result.unrealizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "50",
                result.realizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "250",
                result.totalProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "0",
                result.remainingCreditBalance().amount()
        );

        assertBigDecimalEquals(
                "1000",
                result.netWorth().amount()
        );

        assertEquals(
                USD,
                result.netWorth().currency()
        );

        verify(portfolioClient)
                .getAllPortfolioPositions(AUTHORIZATION_HEADER);

        verify(portfolioClient)
                .getTransactionSummary(AUTHORIZATION_HEADER);

        verify(creditClient)
                .getCredit(AUTHORIZATION_HEADER);

        verifyNoInteractions(
                creditSnapshotMapper,
                remainingCreditCalculator
        );
    }
    @Test
    void shouldBuildDashboardWithZeroRealizedProfitLoss() {
        PortfolioPositionDto position = mock(PortfolioPositionDto.class);
        PriceDto price = mock(PriceDto.class);
        CreditResponse creditResponse = mock(CreditResponse.class);

        TransactionSummaryDto transactionSummary =
                new TransactionSummaryDto(BigDecimal.ZERO, 1);

        PortfolioSnapshotPosition portfolioSnapshot =
                new PortfolioSnapshotPosition(
                        "NVDA",
                        new BigDecimal("2"),
                        new BigDecimal("120"),
                        new BigDecimal("100"),
                        USD
                );

        CreditSnapshot creditSnapshot =
                new CreditSnapshot(
                        new BigDecimal("3000"),
                        CreditStatus.ACTIVE
                );

        List<PortfolioSnapshotPosition> snapshots =
                List.of(portfolioSnapshot);

        when(position.ticker())
                .thenReturn("NVDA");

        when(portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER))
                .thenReturn(List.of(position));

        when(marketClient.getPrice("NVDA"))
                .thenReturn(price);

        when(portfolioSnapshotMapper.toPortfolioSnapshotPosition(
                position,
                price
        )).thenReturn(portfolioSnapshot);

        when(portfolioValueCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("240"));

        when(investedAmountCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("200"));

        when(profitLossCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("40"));

        when(portfolioClient.getTransactionSummary(AUTHORIZATION_HEADER))
                .thenReturn(transactionSummary);

        when(totalProfitLossCalculator.calculate(
                new BigDecimal("40"),
                BigDecimal.ZERO
        )).thenReturn(new BigDecimal("40"));

        when(creditClient.getCredit(AUTHORIZATION_HEADER))
                .thenReturn(Optional.of(creditResponse));

        when(creditSnapshotMapper.toCreditSnapshot(creditResponse))
                .thenReturn(creditSnapshot);

        when(remainingCreditCalculator.calculate(creditSnapshot))
                .thenReturn(new BigDecimal("3000"));

        when(netWorthCalculator.calculate(
                new BigDecimal("240"),
                new BigDecimal("3000")
        )).thenReturn(new BigDecimal("-2760"));

        DashboardDto result =
                dashboardService.getDashboard(AUTHORIZATION_HEADER);

        assertBigDecimalEquals(
                "40",
                result.unrealizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "0",
                result.realizedProfitLoss().amount()
        );

        assertBigDecimalEquals(
                "40",
                result.totalProfitLoss().amount()
        );

        verify(portfolioClient)
                .getAllPortfolioPositions(AUTHORIZATION_HEADER);

        verify(portfolioClient)
                .getTransactionSummary(AUTHORIZATION_HEADER);

        verify(creditClient)
                .getCredit(AUTHORIZATION_HEADER);
    }
    @Test
    void shouldThrowExceptionWhenCreditServiceIsUnavailable() {
// Arrange
        PortfolioPositionDto position = mock(PortfolioPositionDto.class);
        PriceDto price = mock(PriceDto.class);

        TransactionSummaryDto transactionSummary =
                new TransactionSummaryDto(new BigDecimal("50"), 4);

        PortfolioSnapshotPosition portfolioSnapshot =
                new PortfolioSnapshotPosition(
                        "MSFT",
                        new BigDecimal("2"),
                        new BigDecimal("500"),
                        new BigDecimal("400"),
                        USD
                );

        List<PortfolioSnapshotPosition> snapshots =
                List.of(portfolioSnapshot);

        when(position.ticker()).thenReturn("MSFT");

        when(portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER))
                .thenReturn(List.of(position));

        when(marketClient.getPrice("MSFT"))
                .thenReturn(price);

        when(portfolioSnapshotMapper.toPortfolioSnapshotPosition(
                position,
                price
        )).thenReturn(portfolioSnapshot);

        when(portfolioValueCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("1000"));

        when(investedAmountCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("800"));

        when(profitLossCalculator.calculate(snapshots))
                .thenReturn(new BigDecimal("200"));

        when(portfolioClient.getTransactionSummary(AUTHORIZATION_HEADER))
                .thenReturn(transactionSummary);

        when(totalProfitLossCalculator.calculate(
                new BigDecimal("200"),
                new BigDecimal("50")
        )).thenReturn(new BigDecimal("250"));

        when(creditClient.getCredit(AUTHORIZATION_HEADER))
                .thenThrow(new ResourceAccessException("Service unavailable"));

// Act & Assert
        assertThatThrownBy(() ->
                dashboardService.getDashboard(AUTHORIZATION_HEADER))
                .isInstanceOf(ResourceAccessException.class)
                .hasMessage("Service unavailable");

// Verification
        verify(portfolioClient)
                .getAllPortfolioPositions(AUTHORIZATION_HEADER);

        verify(creditClient)
                .getCredit(AUTHORIZATION_HEADER);

        verifyNoInteractions(
                creditSnapshotMapper,
                remainingCreditCalculator,
                netWorthCalculator
        );
    }

    @Test
    void shouldReturnEmptyDashboardWhenUserHasNoFinancialData() {
        TransactionSummaryDto transactionSummaryDto = new TransactionSummaryDto(BigDecimal.ZERO, 0);
        List<PortfolioSnapshotPosition> emptySnapshot = List.of();

        when(portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER)).thenReturn(List.of());
        when(portfolioClient.getTransactionSummary(AUTHORIZATION_HEADER)).thenReturn(transactionSummaryDto);
        when(creditClient.getCredit(AUTHORIZATION_HEADER)).thenReturn(Optional.empty());

        when(portfolioValueCalculator.calculate(emptySnapshot)).thenReturn(BigDecimal.ZERO);
        when(investedAmountCalculator.calculate(emptySnapshot)).thenReturn(BigDecimal.ZERO);
        when(profitLossCalculator.calculate(emptySnapshot)).thenReturn(BigDecimal.ZERO);
        when(totalProfitLossCalculator.calculate(BigDecimal.ZERO, BigDecimal.ZERO)).thenReturn(BigDecimal.ZERO);
        when(netWorthCalculator.calculate(BigDecimal.ZERO, BigDecimal.ZERO)).thenReturn(BigDecimal.ZERO);

        DashboardDto rersult = dashboardService.getDashboard(AUTHORIZATION_HEADER);

        assertTrue(rersult.empty());
        assertBigDecimalEquals("0", rersult.remainingCreditBalance().amount());
        assertBigDecimalEquals("0", rersult.netWorth().amount());
        assertBigDecimalEquals("0", rersult.totalProfitLoss().amount());
        assertBigDecimalEquals("0", rersult.realizedProfitLoss().amount());
        assertBigDecimalEquals("0", rersult.totalPortfolioValue().amount());
        assertBigDecimalEquals("0", rersult.totalInvestedAmount().amount());
        assertBigDecimalEquals("0", rersult.unrealizedProfitLoss().amount());
        assertNotNull(rersult.calculatedAt());
    }

    @Test
    void shouldReturnNonEmptyDashboardWhenOnlyTransactionHistoryExists() {
        TransactionSummaryDto transactionSummaryDto = new TransactionSummaryDto(BigDecimal.ZERO, 2);
        List<PortfolioSnapshotPosition> emptySnapshot = List.of();

        when(portfolioClient.getAllPortfolioPositions(AUTHORIZATION_HEADER)).thenReturn(List.of());
        when(portfolioClient.getTransactionSummary(AUTHORIZATION_HEADER)).thenReturn(transactionSummaryDto);
        when(creditClient.getCredit(AUTHORIZATION_HEADER)).thenReturn(Optional.empty());

        when(portfolioValueCalculator.calculate(emptySnapshot)).thenReturn(BigDecimal.ZERO);
        when(investedAmountCalculator.calculate(emptySnapshot)).thenReturn(BigDecimal.ZERO);
        when(profitLossCalculator.calculate(emptySnapshot)).thenReturn(BigDecimal.ZERO);
        when(totalProfitLossCalculator.calculate(BigDecimal.ZERO, BigDecimal.ZERO)).thenReturn(BigDecimal.ZERO);
        when(netWorthCalculator.calculate(BigDecimal.ZERO, BigDecimal.ZERO)).thenReturn(BigDecimal.ZERO);

        DashboardDto rersult = dashboardService.getDashboard(AUTHORIZATION_HEADER);

        assertFalse(rersult.empty());
        assertBigDecimalEquals("0", rersult.remainingCreditBalance().amount());
        assertBigDecimalEquals("0", rersult.netWorth().amount());
        assertBigDecimalEquals("0", rersult.totalProfitLoss().amount());
        assertBigDecimalEquals("0", rersult.realizedProfitLoss().amount());
        assertBigDecimalEquals("0", rersult.totalPortfolioValue().amount());
        assertBigDecimalEquals("0", rersult.totalInvestedAmount().amount());
        assertBigDecimalEquals("0", rersult.unrealizedProfitLoss().amount());
        assertNotNull(rersult.calculatedAt());
    }

    private void assertBigDecimalEquals(
            String expected,
            BigDecimal actual
    ) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual)
        );
    }
}
