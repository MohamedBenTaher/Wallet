package com.core.wallet.services;

import com.core.wallet.entities.Account;
import com.core.wallet.entities.Transaction;
import com.core.wallet.reporsitory.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountService accountService;

    public TransactionService(TransactionRepository transactionRepository, AccountService accountService) {
        this.transactionRepository = transactionRepository;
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
        Account destination = accountService.getById(destinationAccountId);

        Transaction txn = new Transaction(
                Transaction.Type.TRANSFER, amount, source, destination, idempotencyKey);

        if (source.getBalance().compareTo(amount) < 0) {
            txn.setStatus(Transaction.Status.FAILED);
            return transactionRepository.save(txn);
        }

        source.setBalance(source.getBalance().subtract(amount));
        destination.setBalance(destination.getBalance().add(amount));

        txn.setStatus(Transaction.Status.COMPLETED);
        return transactionRepository.save(txn);
    }
}
