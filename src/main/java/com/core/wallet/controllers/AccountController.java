package com.core.wallet.controllers;

import com.core.wallet.domain.AccountDto;
import com.core.wallet.domain.TransactionDto;
import com.core.wallet.entities.Account;
import com.core.wallet.entities.Transaction;
import com.core.wallet.reporsitory.TransactionRepository;
import com.core.wallet.services.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Accounts", description = "Create accounts, check balances, deposit and withdraw")
public class AccountController {

    private final AccountService accountService;
    private final TransactionRepository transactionRepository;

    public AccountController(AccountService accountService, TransactionRepository transactionRepository) {
        this.accountService = accountService;
        this.transactionRepository = transactionRepository;
    }

    @Operation(summary = "Create a new account")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Account created"),
        @ApiResponse(responseCode = "400", description = "Validation error")
    })
    @PostMapping
    public ResponseEntity<AccountDto.Response> create(@Valid @RequestBody AccountDto.CreateRequest request) {
        Account account = new Account(request.ownerName(), request.currency());
        Account saved = accountService.create(account);
        return ResponseEntity.status(HttpStatus.CREATED).body(AccountDto.Response.from(saved));
    }

    @Operation(summary = "Get account by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Account found"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<AccountDto.Response> getById(@PathVariable String id) {
        Account account = accountService.getById(id);
        return ResponseEntity.ok(AccountDto.Response.from(account));
    }

    @Operation(summary = "List transactions for an account")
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

    @Operation(summary = "Deposit money into an account")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Deposit successful"),
        @ApiResponse(responseCode = "400", description = "Invalid amount"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    @PostMapping("/{id}/deposit")
    public ResponseEntity<TransactionDto.Response> deposit(
            @PathVariable String id,
            @Valid @RequestBody TransactionDto.DepositRequest request) {
        Transaction txn = accountService.deposit(id, request.amount(), request.idempotencyKey());
        return ResponseEntity.ok(TransactionDto.Response.from(txn));
    }

    @Operation(summary = "Withdraw money from an account")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Withdrawal successful"),
        @ApiResponse(responseCode = "400", description = "Invalid amount"),
        @ApiResponse(responseCode = "404", description = "Account not found"),
        @ApiResponse(responseCode = "422", description = "Insufficient funds")
    })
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
