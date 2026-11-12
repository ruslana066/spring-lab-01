
package kz.iitu.springlab.service;

import kz.iitu.springlab.repository.AuditRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PropagationTest {

    @Autowired
    private PropagationDemoService propagationDemoService;

    @Autowired
    private AuditRecordRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void shouldRollbackAuditWithRequired() {
        assertThrows(IllegalStateException.class, () ->
                propagationDemoService.outerWithRequired()
        );

        assertEquals(0, repository.count());
    }

    @Test
    void shouldKeepAuditWithRequiresNew() {
        assertThrows(IllegalStateException.class, () ->
                propagationDemoService.outerWithRequiresNew()
        );

        assertEquals(1, repository.count());
    }
}
