package com.ems.employee_management_system.dto;

public class DepartmentDTO {

    private Long id;
    private String name;
    private Double budget;

    private Boolean approvedAccountsDepartment;

    private Long assignedHrId;
    private String assignedHrUsername;

    private Long employeeCount;

    public DepartmentDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Double getBudget() {
        return budget;
    }

    public void setBudget(Double budget) {
        this.budget = budget;
    }

    public Boolean getApprovedAccountsDepartment() {
        return approvedAccountsDepartment;
    }

    public void setApprovedAccountsDepartment(Boolean approvedAccountsDepartment) {
        this.approvedAccountsDepartment = approvedAccountsDepartment;
    }

    public Long getAssignedHrId() {
        return assignedHrId;
    }

    public void setAssignedHrId(Long assignedHrId) {
        this.assignedHrId = assignedHrId;
    }

    public String getAssignedHrUsername() {
        return assignedHrUsername;
    }

    public void setAssignedHrUsername(String assignedHrUsername) {
        this.assignedHrUsername = assignedHrUsername;
    }

    public Long getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(Long employeeCount) {
        this.employeeCount = employeeCount;
    }
}