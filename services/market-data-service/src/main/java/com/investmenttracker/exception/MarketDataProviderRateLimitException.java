package com.investmenttracker.exception;

public class MarketDataProviderRateLimitException extends RecoverableProviderException {
    public MarketDataProviderRateLimitException(String message) {
        super(message);
    }
}
