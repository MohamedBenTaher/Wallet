package com.core.wallet.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
public class Account {

    @Id
    private String id = UUID.randomUUID().toString();

    private String ownerName;

    @Enumerated(EnumType.STRING)
    private Currency currency;

    private BigDecimal balance;

    @Version
    private Long version;

    protected Account() {}

    public Account(String ownerName, Currency currency) {
        this.ownerName = ownerName;
        this.currency = currency;
        this.balance = BigDecimal.ZERO;
    }

    public String getId() { return id; }
    public String getOwnerName() { return ownerName; }
    public Currency getCurrency() { return currency; }
    public BigDecimal getBalance() { return balance; }
    public Long getVersion() { return version; }

    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public enum Currency {
        DOLLAR, POUND, EURO, MAD
    }
}
