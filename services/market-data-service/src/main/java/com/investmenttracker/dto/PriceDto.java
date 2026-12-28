package com.investmenttracker.dto;

import com.investmenttracker.model.Currency;
import com.investmenttracker.model.MarketDataProvider;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record PriceDto(
        @Schema(
                description = "Financial instrument ticker symbol",
                example = "AAPL"
        )
        String ticker,
        @Schema(
                description = "Latest price returned by the market data provider",
                example = "150.25"
        )
        BigDecimal currentPrice,
        @Schema(
                description = "Currency oof the market price",
                example = "USD"
        )
        Currency currency,
        @Schema(
                description = "Market data provider that returned the price",
                example = "FINNHUB"
        )
        MarketDataProvider provider,
        @Schema(
                description = "Timestamp when the price was retrieved by the service",
                example = "2026-12-28T10:00:00Z"
        )
        Instant updatedAt
) {
}
