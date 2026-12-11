package com.investmenttracker.client;

import com.investmenttracker.model.MarketDataProvider;

public interface ProviderMarketDataClient extends MarketDataClient {
    MarketDataProvider getMarketDataProvider();
}
