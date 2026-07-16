package com.core.wallet.reporsitory;

import com.core.wallet.entities.Account;
import com.core.wallet.entities.Account.Currency;
import com.core.wallet.entities.Transaction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class RepositoriesTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    void shouldSaveAndFindAccount() {
        Account account = new Account("Alice", Currency.EURO);
        accountRepository.save(account);

        Account found = accountRepository.findById(account.getId()).orElseThrow();

        assertThat(found.getOwnerName()).isEqualTo("Alice");
        assertThat(found.getCurrency()).isEqualTo(Currency.EURO);
    }

    @Test
    void shouldReturnEmptyWhenAccountNotFound() {
        Optional<Account> found = accountRepository.findById("does-not-exist");

        assertThat(found).isEmpty();
    }

    @Test
    void shouldSaveTransactionAndFindByIdempotencyKey() {
        Account account = accountRepository.save(new Account("Alice", Currency.EURO));

        Transaction txn = new Transaction(
                Transaction.Type.DEPOSIT,
                new BigDecimal("100.00"),
                null,
                account,
                "idem-xyz"
        );
        txn.setStatus(Transaction.Status.COMPLETED);
        transactionRepository.save(txn);

        Optional<Transaction> found = transactionRepository.findByIdempotencyKey("idem-xyz");

        assertThat(found).isPresent();
        assertThat(found.get().getAmount()).isEqualByComparingTo("100.00");
        assertThat(found.get().getDestination().getId()).isEqualTo(account.getId());
    }

    @Test
    void shouldReturnEmptyWhenIdempotencyKeyNotFound() {
        Optional<Transaction> found = transactionRepository.findByIdempotencyKey("no-such-key");

        assertThat(found).isEmpty();
    }
}
