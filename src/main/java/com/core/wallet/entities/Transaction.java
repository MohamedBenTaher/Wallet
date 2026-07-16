package com.core.wallet.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
public class Transaction {

    @Id
    private String id = UUID.randomUUID().toString();

    @Enumerated(EnumType.STRING)
    private Type type;

    @Enumerated(EnumType.STRING)
    private Status status;

    private BigDecimal amount;

    @ManyToOne
    @JoinColumn(name = "source_id")
    private Account source;

    @ManyToOne
    @JoinColumn(name = "destination_id")
    private Account destination;

    @Column(unique = true)
    private String idempotencyKey;

    private LocalDateTime createdAt = LocalDateTime.now();

    protected Transaction() {}

    public Transaction(Type type, BigDecimal amount, Account source, Account destination, String idempotencyKey) {
        this.type = type;
        this.status = Status.PENDING;
        this.amount = amount;
        this.source = source;
        this.destination = destination;
        this.idempotencyKey = idempotencyKey;
    }

    public String getId() { return id; }
    public Type getType() { return type; }
    public Status getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public Account getSource() { return source; }
    public Account getDestination() { return destination; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setStatus(Status status) { this.status = status; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public void setSource(Account source) { this.source = source; }
    public void setDestination(Account destination) { this.destination = destination; }

    public enum Type {
        DEPOSIT, WITHDRAW, TRANSFER
    }

    public enum Status {
        PENDING, COMPLETED, FAILED
    }
}
