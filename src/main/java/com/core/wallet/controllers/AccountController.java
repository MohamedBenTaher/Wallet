package com.core.wallet.controllers;

import com.core.wallet.domain.AccountDto;
import com.core.wallet.domain.TransactionDto;
import com.core.wallet.entities.Account;
import com.core.wallet.entities.Account.Currency;
import com.core.wallet.entities.Transaction;
import com.core.wallet.reporsitory.TransactionRepository;
import com.core.wallet.services.AccountService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;
    private final TransactionRepository transactionRepository;

    public AccountController(AccountService accountService, TransactionRepository transactionRepository) {
        this.accountService = accountService;
        this.transactionRepository = transactionRepository;
    }

    @PostMapping
    public ResponseEntity<AccountDto.Response> create(@Valid @RequestBody AccountDto.CreateRequest request) {
        Account account = new Account(request.ownerName(), request.currency());
        Account saved = accountService.create(account);
        return ResponseEntity.status(HttpStatus.CREATED).body(AccountDto.Response.from(saved));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountDto.Response> getById(@PathVariable String id) {
        Account account = accountService.getById(id);
        return ResponseEntity.ok(AccountDto.Response.from(account));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionDto.Response>> getTransactions(@PathVariable String id) {
        List<Transaction> transactions = transactionRepository
                .findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        List<TransactionDto.Response> result = transactions.stream()
                .filter(t -> hasAccountInvolved(t, id))
                .map(TransactionDto.Response::from)
                .toList();
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/deposit")
    public ResponseEntity<TransactionDto.Response> deposit(
            @PathVariable String id,
            @Valid @RequestBody TransactionDto.DepositRequest request) {
        Transaction txn = accountService.deposit(id, request.amount(), request.idempotencyKey());
        return ResponseEntity.ok(TransactionDto.Response.from(txn));
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<TransactionDto.Response> withdraw(
            @PathVariable String id,
            @Valid @RequestBody TransactionDto.WithdrawRequest request) {
        Transaction txn = accountService.withdraw(id, request.amount(), request.idempotencyKey());
        return ResponseEntity.ok(TransactionDto.Response.from(txn));
    }

    private boolean hasAccountInvolved(Transaction t, String accountId) {
        return (t.getSource() != null && t.getSource().getId().equals(accountId))
                || (t.getDestination() != null && t.getDestination().getId().equals(accountId));
    }
}
