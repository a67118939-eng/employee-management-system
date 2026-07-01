package com.ems.employee_management_system.mapper;

import com.ems.employee_management_system.dto.EmployeeDTO;
import com.ems.employee_management_system.entity.Employee;
import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {

    private final DepartmentMapper departmentMapper;

    public EmployeeMapper(DepartmentMapper departmentMapper) {
        this.departmentMapper = departmentMapper;
    }

    public EmployeeDTO toDto(Employee employee) {
        if (employee == null) {
            return null;
        }

        EmployeeDTO dto = new EmployeeDTO();

        dto.setId(employee.getId());
        dto.setFirstName(employee.getFirstName());
        dto.setLastName(employee.getLastName());

        String firstName = employee.getFirstName() == null ? "" : employee.getFirstName();
        String lastName = employee.getLastName() == null ? "" : employee.getLastName();
        dto.setFullName((firstName + " " + lastName).trim());

        dto.setEmail(employee.getEmail());
        dto.setAge(employee.getAge());
        dto.setPhoneNumber(employee.getPhoneNumber());
        dto.setProfileDetails(employee.getProfileDetails());

        dto.setSalary(employee.getSalary());
        dto.setPendingBonus(employee.getPendingBonus());
        dto.setPendingDeduction(employee.getPendingDeduction());

        double salary = employee.getSalary() == null ? 0.0 : employee.getSalary();
        double bonus = employee.getPendingBonus() == null ? 0.0 : employee.getPendingBonus();
        double deduction = employee.getPendingDeduction() == null ? 0.0 : employee.getPendingDeduction();

        dto.setNetSalary(salary + bonus - deduction);

        dto.setCurrentProject(employee.getCurrentProject());
        dto.setDepartmentJoinDate(employee.getDepartmentJoinDate());

        dto.setDepartment(departmentMapper.toDto(employee.getDepartment()));

        if (employee.getUser() != null) {
            dto.setUserId(employee.getUser().getId());
            dto.setUsername(employee.getUser().getUsername());
            dto.setUserRole(employee.getUser().getRole().name());
            dto.setUserStatus(employee.getUser().getStatus());
            dto.setAccountJoinDate(employee.getUser().getAccountJoinDate());
        }

        return dto;
    }

    public Employee toEntity(EmployeeDTO dto) {
        if (dto == null) {
            return null;
        }

        Employee employee = new Employee();

        employee.setId(dto.getId());
        employee.setFirstName(dto.getFirstName());
        employee.setLastName(dto.getLastName());
        employee.setEmail(dto.getEmail());
        employee.setAge(dto.getAge());
        employee.setPhoneNumber(dto.getPhoneNumber());
        employee.setProfileDetails(dto.getProfileDetails());

        employee.setSalary(dto.getSalary());
        employee.setPendingBonus(dto.getPendingBonus());
        employee.setPendingDeduction(dto.getPendingDeduction());

        employee.setCurrentProject(dto.getCurrentProject());
        employee.setDepartmentJoinDate(dto.getDepartmentJoinDate());

        employee.setDepartment(departmentMapper.toEntity(dto.getDepartment()));

        return employee;
    }
}