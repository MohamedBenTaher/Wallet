package com.core.wallet.services;

import com.core.wallet.entities.Account;
import com.core.wallet.entities.Transaction;
import com.core.wallet.exception.AccountNotFoundException;
import com.core.wallet.exception.InsufficientFundsException;
import com.core.wallet.exception.InvalidAmountException;
import com.core.wallet.reporsitory.AccountRepository;
import com.core.wallet.reporsitory.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public Account create(Account account) {
        return accountRepository.save(account);
    }

    public Account getById(String id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Transactional
    public Transaction deposit(String accountId, BigDecimal amount, String idempotencyKey) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(amount);
        }

        Optional<Transaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        Account account = getById(accountId);
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        Transaction txn = new Transaction(
                Transaction.Type.DEPOSIT, amount, null, account, idempotencyKey);
        txn.setStatus(Transaction.Status.COMPLETED);
        return transactionRepository.save(txn);
    }

    @Transactional
    public Transaction withdraw(String accountId, BigDecimal amount, String idempotencyKey) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(amount);
        }

        Optional<Transaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        Account account = getById(accountId);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(accountId, account.getBalance(), amount);
        }

        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        Transaction txn = new Transaction(
                Transaction.Type.WITHDRAW, amount, account, null, idempotencyKey);
        txn.setStatus(Transaction.Status.COMPLETED);
        return transactionRepository.save(txn);
    }
}
