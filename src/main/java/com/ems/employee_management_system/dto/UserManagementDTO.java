package com.ems.employee_management_system.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserManagementDTO {

    private Long userId;
    private String username;
    private String role;
    private String status;
    private LocalDate accountJoinDate;

    private Long employeeId;
    private String fullName;
    private String email;
    private Integer age;
    private Double salary;
    private Double pendingBonus;
    private Double pendingDeduction;
    private Double netSalary;

    private String departmentName;
    private LocalDate departmentJoinDate;

    private String currentProject;
}