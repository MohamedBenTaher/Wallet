package com.core.wallet.exception;

import java.math.BigDecimal;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String accountId, BigDecimal balance, BigDecimal requested) {
        super(String.format(
                "Insufficient funds for account %s: balance %s, requested %s",
                accountId, balance.toPlainString(), requested.toPlainString()
        ));
    }
}
