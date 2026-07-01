package com.ems.employee_management_system.mapper;

import com.ems.employee_management_system.dto.DepartmentDTO;
import com.ems.employee_management_system.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public DepartmentDTO toDto(Department department) {
        return toDto(department, 0L);
    }

    public DepartmentDTO toDto(Department department, Long employeeCount) {

        if (department == null) {
            return null;
        }

        DepartmentDTO dto = new DepartmentDTO();

        dto.setId(department.getId());
        dto.setName(department.getName());
        dto.setBudget(department.getBudget());
        dto.setApprovedAccountsDepartment(
                department.getApprovedAccountsDepartment() != null &&
                        department.getApprovedAccountsDepartment()
        );
        dto.setEmployeeCount(employeeCount == null ? 0L : employeeCount);

        if (department.getAssignedHr() != null) {
            dto.setAssignedHrId(department.getAssignedHr().getId());
            dto.setAssignedHrUsername(department.getAssignedHr().getUsername());
        }

        return dto;
    }

    public Department toEntity(DepartmentDTO dto) {

        if (dto == null) {
            return null;
        }

        Department department = new Department();

        department.setId(dto.getId());
        department.setName(dto.getName());
        department.setBudget(dto.getBudget());
        department.setApprovedAccountsDepartment(
                dto.getApprovedAccountsDepartment() != null &&
                        dto.getApprovedAccountsDepartment()
        );

        return department;
    }
}