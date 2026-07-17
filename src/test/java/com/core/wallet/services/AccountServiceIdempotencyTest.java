package com.core.wallet.services;

import com.core.wallet.entities.Account;
import com.core.wallet.entities.Account.Currency;
import com.core.wallet.entities.Transaction;
import com.core.wallet.reporsitory.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(AccountService.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AccountServiceIdempotencyTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldChangeBalanceOnlyOnceWithSameIdempotencyKey() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        String accountId = tx.execute(status -> {
            Account a = accountRepository.save(new Account("Alice", Currency.EURO));
            a.setBalance(new BigDecimal("100.00"));
            return accountRepository.save(a).getId();
        });

        // First call: should work
        tx.executeWithoutResult(status ->
                accountService.deposit(accountId, new BigDecimal("50"), "same-key"));

        Account after = tx.execute(status ->
                accountRepository.findById(accountId).orElseThrow());
        assertThat(after.getBalance()).isEqualByComparingTo("150.00");

        // Second call: same key → must return original txn, NOT add 50 again
        Transaction replayed = tx.execute(status ->
                accountService.deposit(accountId, new BigDecimal("50"), "same-key"));
        assertThat(replayed.getIdempotencyKey()).isEqualTo("same-key");

        Account afterReplay = tx.execute(status ->
                accountRepository.findById(accountId).orElseThrow());
        assertThat(afterReplay.getBalance()).isEqualByComparingTo("150.00");
    }

    @Test
    void shouldChangeBalanceTwiceWithDifferentIdempotencyKeys() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        String accountId = tx.execute(status -> {
            Account a = accountRepository.save(new Account("Alice", Currency.EURO));
            a.setBalance(new BigDecimal("100.00"));
            return accountRepository.save(a).getId();
        });

        tx.executeWithoutResult(status ->
                accountService.deposit(accountId, new BigDecimal("25"), "key-a"));

        tx.executeWithoutResult(status ->
                accountService.deposit(accountId, new BigDecimal("25"), "key-b"));

        Account after = tx.execute(status ->
                accountRepository.findById(accountId).orElseThrow());
        assertThat(after.getBalance()).isEqualByComparingTo("150.00");
    }
}
