package com.core.wallet.controllers;

import com.core.wallet.domain.TransactionDto;
import com.core.wallet.entities.Transaction;
import com.core.wallet.services.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transfers")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<TransactionDto.Response> transfer(
            @Valid @RequestBody TransactionDto.TransferRequest request) {
        Transaction txn = transactionService.transfer(
                request.sourceAccountId(),
                request.destinationAccountId(),
                request.amount(),
                request.idempotencyKey());
        return ResponseEntity.ok(TransactionDto.Response.from(txn));
    }
}
