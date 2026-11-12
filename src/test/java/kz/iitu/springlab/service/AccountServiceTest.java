package kz.iitu.springlab.service;

import kz.iitu.springlab.entity.Account;
import kz.iitu.springlab.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AccountServiceTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository repository;

    private Long aliceId;
    private Long bobId;

    @BeforeEach
    void setUp() {
        repository.deleteAll();

        Account alice = new Account("Alice", new BigDecimal("500.00"));
        Account bob = new Account("Bob", new BigDecimal("200.00"));

        aliceId = repository.saveAndFlush(alice).getId();
        bobId = repository.saveAndFlush(bob).getId();
    }

    @Test
    void shouldTransferMoneySuccessfully() {
        accountService.transfer(
                aliceId, bobId, new BigDecimal("100.00")
        );

        Account alice = repository.findById(aliceId).orElseThrow();
        Account bob = repository.findById(bobId).orElseThrow();

        assertEquals(0, alice.getBalance().compareTo(new BigDecimal("400.00")));
        assertEquals(0, bob.getBalance().compareTo(new BigDecimal("300.00")));
    }

    @Test
    void shouldNotTransferWhenInsufficientFunds() {
        assertThrows(IllegalStateException.class, () ->
                accountService.transfer(
                        aliceId, bobId, new BigDecimal("600.00")
                )
        );

        Account alice = repository.findById(aliceId).orElseThrow();
        Account bob = repository.findById(bobId).orElseThrow();

        assertEquals(0, alice.getBalance().compareTo(new BigDecimal("500.00")));
        assertEquals(0, bob.getBalance().compareTo(new BigDecimal("200.00")));
    }

    @Test
    void shouldRollbackTransactionAfterRuntimeException() {
        assertThrows(RuntimeException.class, () ->
                accountService.transferWithRuntimeException(
                        aliceId, bobId, new BigDecimal("100.00")
                )
        );

        Account alice = repository.findById(aliceId).orElseThrow();
        Account bob = repository.findById(bobId).orElseThrow();

        assertEquals(0, alice.getBalance().compareTo(new BigDecimal("500.00")));
        assertEquals(0, bob.getBalance().compareTo(new BigDecimal("200.00")));
    }

    @Test
    void shouldRollbackTransactionAfterCheckedException() {
        assertThrows(Exception.class, () ->
                accountService.transferWithCheckedException(
                        aliceId, bobId, new BigDecimal("100.00")
                )
        );

        Account alice = repository.findById(aliceId).orElseThrow();
        Account bob = repository.findById(bobId).orElseThrow();

        assertEquals(0, alice.getBalance().compareTo(new BigDecimal("500.00")));
        assertEquals(0, bob.getBalance().compareTo(new BigDecimal("200.00")));
    }
}
