package com.core.wallet.domain;

import com.core.wallet.entities.Account.Currency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class AccountDto {

    public record CreateRequest(
            @NotBlank String ownerName,
            @NotNull Currency currency
    ) {}

    public record Response(
            String id,
            String ownerName,
            Currency currency,
            BigDecimal balance,
            Long version
    ) {
        public static Response from(com.core.wallet.entities.Account account) {
            return new Response(
                    account.getId(),
                    account.getOwnerName(),
                    account.getCurrency(),
                    account.getBalance(),
                    account.getVersion()
            );
        }
    }
}
