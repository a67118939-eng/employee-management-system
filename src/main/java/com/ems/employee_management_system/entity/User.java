package com.ems.employee_management_system.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    private Role role;

    private String status; // PENDING / ACTIVE

    private LocalDate accountJoinDate;

    @PrePersist
    public void onCreate() {
        if (accountJoinDate == null) {
            accountJoinDate = LocalDate.now();
        }
    }
}