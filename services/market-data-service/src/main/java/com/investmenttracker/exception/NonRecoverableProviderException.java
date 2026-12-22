package com.investmenttracker.exception;

public class NonRecoverableProviderException extends MarketDataProviderException {
    public NonRecoverableProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
