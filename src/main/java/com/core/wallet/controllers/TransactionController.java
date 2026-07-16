package com.core.wallet.controllers;

import com.core.wallet.domain.TransactionDto;
import com.core.wallet.entities.Transaction;
import com.core.wallet.services.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transfers")
@Tag(name = "Transfers", description = "Transfer money between accounts")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @Operation(summary = "Transfer money between two accounts")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Transfer successful"),
        @ApiResponse(responseCode = "400", description = "Invalid amount or missing fields"),
        @ApiResponse(responseCode = "404", description = "Source or destination account not found"),
        @ApiResponse(responseCode = "422", description = "Insufficient funds in source account")
    })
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
