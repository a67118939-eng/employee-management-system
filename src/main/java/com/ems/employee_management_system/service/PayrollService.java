package com.ems.employee_management_system.service;

import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.entity.Payroll;
import com.ems.employee_management_system.repository.EmployeeRepository;
import com.ems.employee_management_system.repository.PayrollRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;

    public PayrollService(PayrollRepository payrollRepository,
                          EmployeeRepository employeeRepository,
                          AuditService auditService) {
        this.payrollRepository = payrollRepository;
        this.employeeRepository = employeeRepository;
        this.auditService = auditService;
    }

    public Employee setBaseSalary(Long employeeId, Double salary, String performedBy, String reason) {
        requireNonNegative(salary, "Salary");
        Employee employee = employeeRepository.findById(employeeId).orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        Double previous = employee.getSalary();
        employee.setSalary(salary);
        Employee saved = employeeRepository.save(employee);
        auditService.log("SALARY_UPDATED", performedBy,
                "Employee " + employeeId + " salary changed from " + value(previous) + " to " + value(salary) + reasonSuffix(reason));
        return saved;
    }

    public Employee addBonus(Long employeeId, Double bonus, String performedBy, String reason) {
        requireNonNegative(bonus, "Bonus");
        Employee employee = employeeRepository.findById(employeeId).orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        employee.setPendingBonus((employee.getPendingBonus() == null ? 0 : employee.getPendingBonus()) + bonus);
        Employee saved = employeeRepository.save(employee);
        auditService.log("BONUS_ADDED", performedBy,
                "Employee " + employeeId + " bonus increased by " + value(bonus) + "; pending bonus is " + value(saved.getPendingBonus()) + reasonSuffix(reason));
        return saved;
    }

    public Employee setBonus(Long employeeId, Double bonus, String performedBy, String reason) {
        requireNonNegative(bonus, "Bonus");
        Employee employee = employeeRepository.findById(employeeId).orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        Double previous = employee.getPendingBonus();
        employee.setPendingBonus(bonus);
        Employee saved = employeeRepository.save(employee);
        auditService.log("BONUS_UPDATED", performedBy,
                "Employee " + employeeId + " pending bonus changed from " + value(previous) + " to " + value(bonus) + reasonSuffix(reason));
        return saved;
    }

    public Employee addDeduction(Long employeeId, Double deduction, String performedBy, String reason) {
        requireNonNegative(deduction, "Deduction");
        Employee employee = employeeRepository.findById(employeeId).orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        employee.setPendingDeduction((employee.getPendingDeduction() == null ? 0 : employee.getPendingDeduction()) + deduction);
        Employee saved = employeeRepository.save(employee);
        auditService.log("DEDUCTION_ADDED", performedBy,
                "Employee " + employeeId + " deduction increased by " + value(deduction) + "; pending deduction is " + value(saved.getPendingDeduction()) + reasonSuffix(reason));
        return saved;
    }

    public Employee setDeduction(Long employeeId, Double deduction, String performedBy, String reason) {
        requireNonNegative(deduction, "Deduction");
        Employee employee = employeeRepository.findById(employeeId).orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        Double previous = employee.getPendingDeduction();
        employee.setPendingDeduction(deduction);
        Employee saved = employeeRepository.save(employee);
        auditService.log("DEDUCTION_UPDATED", performedBy,
                "Employee " + employeeId + " pending deduction changed from " + value(previous) + " to " + value(deduction) + reasonSuffix(reason));
        return saved;
    }

    public Payroll generatePayroll(Long employeeId, String monthYear, String performedBy) {
        Employee employee = employeeRepository.findById(employeeId).orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        
        Double base = employee.getSalary() == null ? 0.0 : employee.getSalary();
        Double bonus = employee.getPendingBonus() == null ? 0.0 : employee.getPendingBonus();
        Double deduction = employee.getPendingDeduction() == null ? 0.0 : employee.getPendingDeduction();
        Double net = base + bonus - deduction;

        Payroll payroll = new Payroll();
        payroll.setEmployee(employee);
        payroll.setMonthYear(monthYear);
        payroll.setBaseSalary(base);
        payroll.setTotalBonus(bonus);
        payroll.setTotalDeduction(deduction);
        payroll.setNetSalary(net);
        payroll.setPaymentDate(LocalDate.now());

        // Reset pendings
        employee.setPendingBonus(0.0);
        employee.setPendingDeduction(0.0);
        employeeRepository.save(employee);

        Payroll saved = payrollRepository.save(payroll);
        auditService.log("PAYROLL_GENERATED", performedBy,
                "Generated payroll for employee " + employeeId + " for " + monthYear + "; net salary " + value(net));
        return saved;
    }

    public List<Payroll> getAllPayrolls() {
        return payrollRepository.findAll();
    }

    public List<Payroll> getEmployeePayrolls(Long employeeId) {
        return payrollRepository.findByEmployeeId(employeeId);
    }

    private void requireNonNegative(Double amount, String field) {
        if (amount == null || amount < 0) {
            throw new IllegalArgumentException(field + " must be zero or greater");
        }
    }

    private String value(Double amount) {
        return String.valueOf(amount == null ? 0.0 : amount);
    }

    private String reasonSuffix(String reason) {
        if (reason == null || reason.isBlank()) {
            return "";
        }
        return "; reason: " + reason.trim();
    }
}
