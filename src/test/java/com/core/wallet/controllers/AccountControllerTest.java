package com.core.wallet.controllers;

import com.core.wallet.domain.AccountDto;
import com.core.wallet.domain.TransactionDto;
import com.core.wallet.entities.Account;
import com.core.wallet.entities.Account.Currency;
import com.core.wallet.entities.Transaction;
import com.core.wallet.exception.GlobalExceptionHandler;
import com.core.wallet.exception.InsufficientFundsException;
import com.core.wallet.reporsitory.TransactionRepository;
import com.core.wallet.security.JwtFilter;
import com.core.wallet.services.AccountService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AccountController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AccountService accountService;

    @MockBean
    private TransactionRepository transactionRepository;

    @MockBean
    private JwtFilter jwtFilter;

    @Test
    void shouldReturn201WhenCreatingAccount() throws Exception {
        Account saved = new Account("Alice", Currency.EURO);
        when(accountService.create(any())).thenReturn(saved);

        String body = objectMapper.writeValueAsString(
                new AccountDto.CreateRequest("Alice", Currency.EURO));

        mockMvc.perform(post("/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerName").value("Alice"))
                .andExpect(jsonPath("$.currency").value("EURO"))
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void shouldReturn200WhenDepositSucceeds() throws Exception {
        Transaction txn = new Transaction(
                Transaction.Type.DEPOSIT, new BigDecimal("50"), null,
                new Account("Alice", Currency.EURO), "key-1");
        txn.setStatus(Transaction.Status.COMPLETED);
        when(accountService.deposit(eq("acc-1"), any(), eq("key-1")))
                .thenReturn(txn);

        String body = objectMapper.writeValueAsString(
                new TransactionDto.DepositRequest(new BigDecimal("50"), "key-1"));

        mockMvc.perform(post("/accounts/acc-1/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.amount").value(50));
    }

    @Test
    void shouldReturn422WhenInsufficientFunds() throws Exception {
        when(accountService.withdraw(eq("acc-1"), any(), eq("key-1")))
                .thenThrow(new InsufficientFundsException("acc-1", BigDecimal.ZERO, new BigDecimal("100")));

        String body = objectMapper.writeValueAsString(
                new TransactionDto.WithdrawRequest(new BigDecimal("100"), "key-1"));

        mockMvc.perform(post("/accounts/acc-1/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value(
                        "Insufficient funds for account acc-1: balance 0, requested 100"));
    }

    @Test
    void shouldReturn400WhenNegativeAmount() throws Exception {
        String body = objectMapper.writeValueAsString(
                new TransactionDto.DepositRequest(new BigDecimal("-10"), "key-1"));

        mockMvc.perform(post("/accounts/acc-1/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(accountService, never()).deposit(any(), any(), any());
    }
}
