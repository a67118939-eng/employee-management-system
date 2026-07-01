package com.ems.employee_management_system.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;
    private String email;
    private Integer age;
    private String phoneNumber;
    private Double salary;
    private String profileDetails;

    private Double pendingBonus;
    private Double pendingDeduction;

    private String currentProject;

    private LocalDate departmentJoinDate;

    @OneToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "department_id")
    private Department department;

    @PrePersist
    public void onCreate() {
        if (departmentJoinDate == null && department != null) {
            departmentJoinDate = LocalDate.now();
        }

        if (pendingBonus == null) {
            pendingBonus = 0.0;
        }

        if (pendingDeduction == null) {
            pendingDeduction = 0.0;
        }

        if (salary == null) {
            salary = 0.0;
        }
    }
}