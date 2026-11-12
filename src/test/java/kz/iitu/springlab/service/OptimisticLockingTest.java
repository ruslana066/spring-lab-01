
package kz.iitu.springlab.service;

import kz.iitu.springlab.entity.Account;
import kz.iitu.springlab.repository.AccountRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OptimisticLockingTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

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
    void shouldDetectOptimisticLockConflict() {
        EntityManager em1 = entityManagerFactory.createEntityManager();
        EntityManager em2 = entityManagerFactory.createEntityManager();

        try {
            em1.getTransaction().begin();
            em2.getTransaction().begin();

            Account account1 = em1.find(Account.class, accountId);
            Account account2 = em2.find(Account.class, accountId);

            account1.credit(new BigDecimal("200.00"));
            em1.getTransaction().commit();

            account2.debit(new BigDecimal("200.00"));

            assertThrows(RuntimeException.class, () ->
                    em2.getTransaction().commit()
            );

            Account result = accountRepository.findById(accountId).orElseThrow();

            assertEquals(new BigDecimal("1200.00"), result.getBalance());

        } finally {
            if (em1.isOpen()) {
                em1.close();
            }

            if (em2.isOpen()) {
                if (em2.getTransaction().isActive()) {
                    em2.getTransaction().rollback();
                }
                em2.close();
            }
        }
    }
}
