package com.investmenttracker.exception;

public class RecoverableProviderException extends MarketDataProviderException {
    public RecoverableProviderException(String message) {
        super(message);
    }
}
