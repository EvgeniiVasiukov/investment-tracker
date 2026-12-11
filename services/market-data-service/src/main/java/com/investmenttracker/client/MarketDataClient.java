package com.investmenttracker.client;

import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.model.MarketDataProvider;

public interface MarketDataClient {
    PriceDto getPrice(String ticker);
    MarketDataProvider getMarketDataProvider();
}
