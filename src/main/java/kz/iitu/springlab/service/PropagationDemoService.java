package kz.iitu.springlab.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PropagationDemoService {

    private final AuditService auditService;

    public PropagationDemoService(AuditService auditService) {
        this.auditService = auditService;
    }

    @Transactional
    public void outerWithRequired() {
        auditService.writeAuditRequired("Audit with REQUIRED");

        throw new IllegalStateException("Outer transaction failed");
    }

    @Transactional
    public void outerWithRequiresNew() {
        auditService.writeAuditRequiresNew("Audit with REQUIRES_NEW");

        throw new IllegalStateException("Outer transaction failed");
    }
}