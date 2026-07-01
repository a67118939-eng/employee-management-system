package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.dto.EmployeeDTO;
import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.mapper.EmployeeMapper;
import com.ems.employee_management_system.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/employee")
public class EmployeeProfileController {

    private final EmployeeService employeeService;
    private final EmployeeMapper employeeMapper;

    public EmployeeProfileController(EmployeeService employeeService, EmployeeMapper employeeMapper) {
        this.employeeService = employeeService;
        this.employeeMapper = employeeMapper;
    }

    @GetMapping("/profile")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public EmployeeDTO getOwnProfile(Principal principal) {
        return employeeMapper.toDto(employeeService.findByUsername(principal.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('HR')")
    public EmployeeDTO getEmployeeById(@PathVariable Long id) {
        return employeeMapper.toDto(employeeService.getEmployeeById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR')")
    public EmployeeDTO updateEmployee(@PathVariable Long id, @Valid @RequestBody EmployeeDTO employeeDTO) {
        Employee employee = employeeService.getEmployeeById(id);
        employee.setFirstName(employeeDTO.getFirstName());
        employee.setLastName(employeeDTO.getLastName());
        employee.setEmail(employeeDTO.getEmail());
        employee.setAge(employeeDTO.getAge());
        employee.setPhoneNumber(employeeDTO.getPhoneNumber());
        employee.setProfileDetails(employeeDTO.getProfileDetails());
        employee.setSalary(employeeDTO.getSalary());
        employee.setPendingBonus(employeeDTO.getPendingBonus());
        employee.setPendingDeduction(employeeDTO.getPendingDeduction());
        return employeeMapper.toDto(employeeService.saveEmployee(employee));
    }
}
