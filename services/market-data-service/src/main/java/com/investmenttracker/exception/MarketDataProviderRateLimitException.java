package com.investmenttracker.exception;

public class MarketDataProviderRateLimitException extends RecoverableProviderException {
    public MarketDataProviderRateLimitException(String message, Throwable cause) {
        super(message, cause);
    }
    public MarketDataProviderRateLimitException(String message) {
        super(message);
    }
}
