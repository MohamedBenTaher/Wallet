package com.core.wallet.services;

import com.core.wallet.entities.Account;
import com.core.wallet.entities.Transaction;
import com.core.wallet.exception.InsufficientFundsException;
import com.core.wallet.reporsitory.AccountRepository;
import com.core.wallet.reporsitory.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AccountService accountService;

    public TransactionService(TransactionRepository transactionRepository,
                              AccountRepository accountRepository,
                              AccountService accountService) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.accountService = accountService;
    }

    @Transactional
    public Transaction transfer(String sourceAccountId, String destinationAccountId,
                                BigDecimal amount, String idempotencyKey) {
        Optional<Transaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        Account source = accountService.getById(sourceAccountId);

        if (source.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(sourceAccountId, source.getBalance(), amount);
        }

        // Debit source FIRST — if destination lookup fails, @Transactional rolls this back
        source.setBalance(source.getBalance().subtract(amount));
        accountRepository.save(source);

        // Lookup destination — may throw AccountNotFoundException → rollback
        Account destination = accountService.getById(destinationAccountId);
        destination.setBalance(destination.getBalance().add(amount));
        accountRepository.save(destination);

        Transaction txn = new Transaction(
                Transaction.Type.TRANSFER, amount, source, destination, idempotencyKey);
        txn.setStatus(Transaction.Status.COMPLETED);
        return transactionRepository.save(txn);
    }
}
