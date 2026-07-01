package com.ems.employee_management_system.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class EmployeeDTO {

    private Long id;

    private String firstName;
    private String lastName;
    private String fullName;

    private String email;
    private Integer age;
    private String phoneNumber;
    private String profileDetails;

    private Double salary;
    private Double pendingBonus;
    private Double pendingDeduction;
    private Double netSalary;

    private String currentProject;
    private LocalDate departmentJoinDate;

    private Long userId;
    private String username;
    private String userRole;
    private String userStatus;
    private LocalDate accountJoinDate;

    private DepartmentDTO department;
}