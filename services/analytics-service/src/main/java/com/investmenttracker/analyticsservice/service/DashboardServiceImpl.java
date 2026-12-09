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
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class DashboardServiceImpl implements DashboardService {

    //MAPPERS
    private final PortfolioSnapshotMapper portfolioSnapshotMapper;
    private final CreditSnapshotMapper creditSnapshotMapper;
    //CALCULATORS
    private final InvestedAmountCalculator investedAmountCalculator;
    private final NetWorthCalculator netWorthCalculator;
    private final PortfolioValueCalculator portfolioValueCalculator;
    private final ProfitLossCalculator profitLossCalculator;
    private final RemainingCreditCalculator remainingCreditCalculator;
    private final TotalProfitLossCalculator totalProfitLossCalculator;
    //CLIENTS
    private final CreditClient creditClient;
    private final PortfolioClient portfolioClient;
    private final MarketClient marketClient;

    public DashboardServiceImpl(PortfolioSnapshotMapper portfolioSnapshotMapper, CreditSnapshotMapper creditSnapshotMapper, InvestedAmountCalculator investedAmountCalculator, NetWorthCalculator netWorthCalculator, PortfolioValueCalculator portfolioValueCalculator, ProfitLossCalculator profitLossCalculator, RemainingCreditCalculator remainingCreditCalculator, CreditClient creditClient, PortfolioClient portfolioClient, MarketClient marketClient, TotalProfitLossCalculator totalProfitLossCalculator) {
        this.portfolioSnapshotMapper = portfolioSnapshotMapper;
        this.creditSnapshotMapper = creditSnapshotMapper;
        this.investedAmountCalculator = investedAmountCalculator;
        this.netWorthCalculator = netWorthCalculator;
        this.portfolioValueCalculator = portfolioValueCalculator;
        this.profitLossCalculator = profitLossCalculator;
        this.remainingCreditCalculator = remainingCreditCalculator;
        this.totalProfitLossCalculator = totalProfitLossCalculator;
        this.creditClient = creditClient;
        this.portfolioClient = portfolioClient;
        this.marketClient = marketClient;
    }

    @Override
    public DashboardDto getDashboard(String authToken) {
        log.info("Getting dashboard");
        List<PortfolioPositionDto> allPortfolioPositions = portfolioClient.getAllPortfolioPositions(authToken);

        List<PortfolioSnapshotPosition> portfolioSnapshotPositions = buildPortfolioSnapshot(allPortfolioPositions);
        var totalPortfolioValue = portfolioValueCalculator.calculate(portfolioSnapshotPositions);
        var totalInvestedAmount = investedAmountCalculator.calculate(portfolioSnapshotPositions);
        var unrealizedProfitLoss = profitLossCalculator.calculate(portfolioSnapshotPositions);
        var transactionSummary = portfolioClient.getTransactionSummary(authToken);
        var realizedProfitLoss = transactionSummary.realizedProfitLoss();
        var totalProfitLoss = totalProfitLossCalculator.calculate(unrealizedProfitLoss, realizedProfitLoss);
        Optional<CreditResponse> credit = creditClient.getCredit(authToken);
        boolean empty = credit.isEmpty() && allPortfolioPositions.isEmpty() && (transactionSummary.totalTransactions() == 0);

        var remainingCredit = credit
                .map(this::buildCreditSnapshot)
                .map(remainingCreditCalculator::calculate)
                .orElse(BigDecimal.ZERO);

        var netWorth = netWorthCalculator.calculate(totalPortfolioValue, remainingCredit);
        var currency = resolveCurrency(portfolioSnapshotPositions);

        var dashboard = new DashboardDto(
                new MoneyDto(totalPortfolioValue, currency),
                new MoneyDto(totalInvestedAmount, currency),
                new MoneyDto(unrealizedProfitLoss, currency),
                new MoneyDto(remainingCredit, currency),
                new MoneyDto(netWorth, currency),
                new MoneyDto(realizedProfitLoss, currency),
                new MoneyDto(totalProfitLoss, currency),
                Instant.now(),
                empty)
        ;
        log.info("Dashboard calculations completed successfully");
        log.atDebug()
                .addKeyValue("positionsCount", portfolioSnapshotPositions.size())
                .log("Portfolio snapshot built");
        return dashboard;
    }

    private List<PortfolioSnapshotPosition> buildPortfolioSnapshot(List<PortfolioPositionDto> positions) {
        if (positions == null || positions.isEmpty()) {
            return List.of();
        }
        return positions.stream()
                .map(position -> {
                    PriceDto price = marketClient.getPrice(position.ticker());
                    return portfolioSnapshotMapper.toPortfolioSnapshotPosition(position, price);
                }
                )
                .toList();
    }
    private Currency resolveCurrency(List<PortfolioSnapshotPosition> portfolioSnapshot) {
        return portfolioSnapshot.stream()
                .findFirst()
                .map(PortfolioSnapshotPosition::currency)
                .orElse(null);
    }
    private CreditSnapshot buildCreditSnapshot(CreditResponse creditResponse) {
        return creditSnapshotMapper.toCreditSnapshot(creditResponse);
    }

}
