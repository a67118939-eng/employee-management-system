package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.entity.AuditLog;
import com.ems.employee_management_system.service.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HR')")
    public List<AuditLog> getAuditLogs() {
        return auditService.getAllLogs();
    }
}