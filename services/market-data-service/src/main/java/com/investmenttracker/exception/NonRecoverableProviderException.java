package com.investmenttracker.exception;

public class NonRecoverableProviderException extends MarketDataProviderException {
    public NonRecoverableProviderException(String message) {
        super(message);
    }
}
