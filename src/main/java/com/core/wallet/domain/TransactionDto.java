package com.core.wallet.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionDto {

    public record DepositRequest(
            @NotNull @Positive BigDecimal amount,
            @NotBlank String idempotencyKey
    ) {}

    public record WithdrawRequest(
            @NotNull @Positive BigDecimal amount,
            @NotBlank String idempotencyKey
    ) {}

    public record TransferRequest(
            @NotBlank String sourceAccountId,
            @NotBlank String destinationAccountId,
            @NotNull @Positive BigDecimal amount,
            @NotBlank String idempotencyKey
    ) {}

    public record Response(
            String id,
            String type,
            String status,
            BigDecimal amount,
            String sourceAccountId,
            String destinationAccountId,
            String idempotencyKey,
            LocalDateTime createdAt
    ) {
        public static Response from(com.core.wallet.entities.Transaction txn) {
            return new Response(
                    txn.getId(),
                    txn.getType().name(),
                    txn.getStatus().name(),
                    txn.getAmount(),
                    txn.getSource() != null ? txn.getSource().getId() : null,
                    txn.getDestination() != null ? txn.getDestination().getId() : null,
                    txn.getIdempotencyKey(),
                    txn.getCreatedAt()
            );
        }
    }
}
