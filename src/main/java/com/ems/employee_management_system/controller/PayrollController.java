package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.dto.EmployeeDTO;
import com.ems.employee_management_system.dto.PayrollAdjustmentRequest;
import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.entity.Payroll;
import com.ems.employee_management_system.mapper.EmployeeMapper;
import com.ems.employee_management_system.service.EmployeeService;
import com.ems.employee_management_system.service.PayrollService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payroll")
public class PayrollController {

    private final PayrollService payrollService;
    private final EmployeeService employeeService;
    private final EmployeeMapper employeeMapper;

    public PayrollController(PayrollService payrollService, EmployeeService employeeService, EmployeeMapper employeeMapper) {
        this.payrollService = payrollService;
        this.employeeService = employeeService;
        this.employeeMapper = employeeMapper;
    }

    @PatchMapping("/{employeeId}/base-salary")
    @PreAuthorize("hasRole('HR')")
    public EmployeeDTO setBaseSalary(@PathVariable Long employeeId,
                                     @Valid @RequestBody PayrollAdjustmentRequest request,
                                     Principal principal) {
        Employee e = payrollService.setBaseSalary(employeeId, request.getAmount(), principal.getName(), request.getReason());
        return employeeMapper.toDto(e);
    }

    @PatchMapping("/{employeeId}/bonus")
    @PreAuthorize("hasRole('HR')")
    public EmployeeDTO addBonus(@PathVariable Long employeeId,
                                @Valid @RequestBody PayrollAdjustmentRequest request,
                                Principal principal) {
        Employee e = payrollService.addBonus(employeeId, request.getAmount(), principal.getName(), request.getReason());
        return employeeMapper.toDto(e);
    }

    @PutMapping("/{employeeId}/bonus")
    @PreAuthorize("hasRole('HR')")
    public EmployeeDTO setBonus(@PathVariable Long employeeId,
                                @Valid @RequestBody PayrollAdjustmentRequest request,
                                Principal principal) {
        Employee e = payrollService.setBonus(employeeId, request.getAmount(), principal.getName(), request.getReason());
        return employeeMapper.toDto(e);
    }

    @PatchMapping("/{employeeId}/deduction")
    @PreAuthorize("hasRole('HR')")
    public EmployeeDTO addDeduction(@PathVariable Long employeeId,
                                    @Valid @RequestBody PayrollAdjustmentRequest request,
                                    Principal principal) {
        Employee e = payrollService.addDeduction(employeeId, request.getAmount(), principal.getName(), request.getReason());
        return employeeMapper.toDto(e);
    }

    @PutMapping("/{employeeId}/deduction")
    @PreAuthorize("hasRole('HR')")
    public EmployeeDTO setDeduction(@PathVariable Long employeeId,
                                    @Valid @RequestBody PayrollAdjustmentRequest request,
                                    Principal principal) {
        Employee e = payrollService.setDeduction(employeeId, request.getAmount(), principal.getName(), request.getReason());
        return employeeMapper.toDto(e);
    }

    @PostMapping("/{employeeId}/generate")
    @PreAuthorize("hasRole('HR')")
    public Payroll generatePayroll(@PathVariable Long employeeId, @RequestBody Map<String, String> payload, Principal principal) {
        return payrollService.generatePayroll(employeeId, payload.get("monthYear"), principal.getName());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HR')")
    public List<Payroll> getAllPayrolls() {
        return payrollService.getAllPayrolls();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public List<Payroll> getMyPayrolls(Principal principal) {
        Employee me = employeeService.findByUsername(principal.getName());
        return payrollService.getEmployeePayrolls(me.getId());
    }
}
