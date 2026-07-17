package com.core.wallet.services;

import com.core.wallet.entities.Account;
import com.core.wallet.entities.Account.Currency;
import com.core.wallet.exception.AccountNotFoundException;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@Import({TransactionService.class, AccountService.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TransactionServiceRollbackTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldRollbackSourceDebitWhenDestinationNotFound() {
        // Step 1 — persist source in its OWN committed transaction
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        String sourceId = tx.execute(status -> {
            Account a = new Account("Alice", Currency.EURO);
            a.setBalance(new BigDecimal("100.00"));
            return accountRepository.save(a).getId();
        });

        // Step 2 — run failed transfer (tx rolls back)
        assertThrows(AccountNotFoundException.class, () -> tx.execute(status -> {
            transactionService.transfer(sourceId, "non-existent", new BigDecimal("50"), "key-rb");
            return null;
        }));

        // Step 3 — read from a CLEAN third transaction
        Account reloaded = tx.execute(status ->
                accountRepository.findById(sourceId).orElseThrow());

        assertThat(reloaded.getBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    void shouldCompleteTransferBetweenTwoRealAccounts() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        String aliceId = tx.execute(status -> {
            Account a = new Account("Alice", Currency.EURO);
            a.setBalance(new BigDecimal("100.00"));
            return accountRepository.save(a).getId();
        });

        String bobId = tx.execute(status ->
                accountRepository.save(new Account("Bob", Currency.EURO)).getId());

        tx.executeWithoutResult(status ->
                transactionService.transfer(aliceId, bobId, new BigDecimal("30"), "key-ok"));

        Account reloadedAlice = tx.execute(status ->
                accountRepository.findById(aliceId).orElseThrow());
        Account reloadedBob = tx.execute(status ->
                accountRepository.findById(bobId).orElseThrow());

        assertThat(reloadedAlice.getBalance()).isEqualByComparingTo("70.00");
        assertThat(reloadedBob.getBalance()).isEqualByComparingTo("30.00");
    }
}
