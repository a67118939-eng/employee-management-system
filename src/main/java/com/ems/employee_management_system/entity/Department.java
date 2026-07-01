package com.ems.employee_management_system.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Double budget;

    private Boolean approvedAccountsDepartment = false;

    @ManyToOne
    @JoinColumn(name = "assigned_hr_user_id")
    private User assignedHr;

    public Department() {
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

    public User getAssignedHr() {
        return assignedHr;
    }

    public void setAssignedHr(User assignedHr) {
        this.assignedHr = assignedHr;
    }
}