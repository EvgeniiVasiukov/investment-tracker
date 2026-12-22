package com.investmenttracker.exception;

public class NoAvailableMarketDataProviderException extends MarketDataProviderException {
    public NoAvailableMarketDataProviderException(String message) {
        super(message);
    }
}
