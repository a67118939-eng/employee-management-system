package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.dto.EmployeeDTO;
import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.mapper.EmployeeMapper;
import com.ems.employee_management_system.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeMapper employeeMapper;

    public EmployeeController(EmployeeService employeeService,
                              EmployeeMapper employeeMapper) {
        this.employeeService = employeeService;
        this.employeeMapper = employeeMapper;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HR')")
    public List<EmployeeDTO> getAllEmployees() {
        return employeeService.getAllEmployees()
                .stream()
                .map(employeeMapper::toDto)
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HR')")
    public EmployeeDTO createEmployee(@Valid @RequestBody EmployeeDTO employeeDTO) {

        Employee employee = employeeMapper.toEntity(employeeDTO);

        Employee savedEmployee = employeeService.saveEmployee(employee);

        return employeeMapper.toDto(savedEmployee);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public EmployeeDTO getMyProfile(Principal principal) {

        Employee employee = employeeService.findByUsername(principal.getName());

        return employeeMapper.toDto(employee);
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public EmployeeDTO updateMyProfile(@Valid @RequestBody EmployeeDTO employeeDTO,
                                       Principal principal) {

        Employee employee = employeeService.findByUsername(principal.getName());

        employee.setFirstName(employeeDTO.getFirstName());
        employee.setLastName(employeeDTO.getLastName());
        employee.setEmail(employeeDTO.getEmail());
        employee.setAge(employeeDTO.getAge());
        employee.setPhoneNumber(employeeDTO.getPhoneNumber());
        employee.setProfileDetails(employeeDTO.getProfileDetails());

        Employee savedEmployee = employeeService.saveEmployee(employee);

        return employeeMapper.toDto(savedEmployee);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public void deleteEmployee(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
    }
}