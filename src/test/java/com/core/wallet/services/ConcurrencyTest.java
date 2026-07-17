package com.core.wallet.services;

import com.core.wallet.entities.Account;
import com.core.wallet.entities.Account.Currency;
import com.core.wallet.reporsitory.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(AccountService.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcurrencyTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldPreventNegativeBalanceUnderConcurrentWithdrawals() throws Exception {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        // Create account with 100 — only enough for ONE withdrawal of 80
        String accountId = tx.execute(status -> {
            Account a = accountRepository.save(new Account("Alice", Currency.EURO));
            a.setBalance(new BigDecimal("100.00"));
            return accountRepository.save(a).getId();
        });

        int threads = 10;
        BigDecimal withdrawAmount = new BigDecimal("80");
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger conflicts = new AtomicInteger(0);
        AtomicInteger otherFailures = new AtomicInteger(0);
        List<Exception> unexpected = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final String key = "concurrent-" + i;
            executor.submit(() -> {
                try {
                    startLatch.await(); // all threads wait for the signal
                    accountService.withdraw(accountId, withdrawAmount, key);
                    successes.incrementAndGet();
                } catch (ObjectOptimisticLockingFailureException e) {
                    conflicts.incrementAndGet();
                } catch (Exception e) {
                    otherFailures.incrementAndGet();
                    unexpected.add(e);
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        // Release all threads at once
        startLatch.countDown();
        doneLatch.await();
        executor.shutdown();

        // Assert: exactly 1 withdrawal succeeded (100 / 80 = 1), the rest got 409
        assertThat(successes.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(threads - 1);
        assertThat(otherFailures.get()).isEqualTo(0);
        assertThat(unexpected).isEmpty();

        // Assert: final balance is NOT negative
        Account reloaded = tx.execute(status ->
                accountRepository.findById(accountId).orElseThrow());
        assertThat(reloaded.getBalance()).isEqualByComparingTo("20.00");
    }
}
