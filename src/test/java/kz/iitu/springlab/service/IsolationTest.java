
package kz.iitu.springlab.service;

import kz.iitu.springlab.entity.Account;
import kz.iitu.springlab.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class IsolationTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long accountId;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();

        Account account = accountRepository.saveAndFlush(
                new Account("Alice", new BigDecimal("1000.00"))
        );

        accountId = account.getId();
    }

    @Test
    void readCommittedShouldSeeUpdatedValue() throws Exception {
        BigDecimal result = runExperiment(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        assertEquals(new BigDecimal("1500.00"), result);
    }

    @Test
    void repeatableReadShouldSeeOriginalValue() throws Exception {
        BigDecimal result = runExperiment(
                TransactionDefinition.ISOLATION_REPEATABLE_READ
        );

        assertEquals(new BigDecimal("1000.00"), result);
    }

    private BigDecimal runExperiment(int isolationLevel) throws Exception {
        TransactionTemplate transactionA =
                new TransactionTemplate(transactionManager);
        transactionA.setIsolationLevel(isolationLevel);

        TransactionTemplate transactionB =
                new TransactionTemplate(transactionManager);
        transactionB.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        CountDownLatch firstRead = new CountDownLatch(1);
        CountDownLatch updateFinished = new CountDownLatch(1);

        ExecutorService executor = Executors.newSingleThreadExecutor();

        try {
            Future<BigDecimal> result = executor.submit(() ->
                    transactionA.execute(status -> {
                        BigDecimal firstBalance = jdbcTemplate.queryForObject(
                                "SELECT balance FROM accounts WHERE id = ?",
                                BigDecimal.class,
                                accountId
                        );

                        firstRead.countDown();

                        try {
                            if (!updateFinished.await(10, TimeUnit.SECONDS)) {
                                throw new IllegalStateException("Update timeout");
                            }
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(e);
                        }

                        return jdbcTemplate.queryForObject(
                                "SELECT balance FROM accounts WHERE id = ?",
                                BigDecimal.class,
                                accountId
                        );
                    })
            );

            assertTrue(firstRead.await(10, TimeUnit.SECONDS));

            try {
                transactionB.execute(status -> {
                    jdbcTemplate.update(
                            "UPDATE accounts SET balance = ?, version = version + 1 WHERE id = ?",
                            new BigDecimal("1500.00"),
                            accountId
                    );
                    return null;
                });
            } finally {
                updateFinished.countDown();
            }

            return result.get(10, TimeUnit.SECONDS);

        } finally {
            updateFinished.countDown();
            executor.shutdownNow();
        }
    }
}
