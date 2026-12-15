package com.investmenttracker.exception;

public class RecoverableProviderException extends MarketDataProviderException {
    public RecoverableProviderException(String message, Throwable cause) {
        super(message, cause);
    }
    public RecoverableProviderException(String message) {super(message);}
}
