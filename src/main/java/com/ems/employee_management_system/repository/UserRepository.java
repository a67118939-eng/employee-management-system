package com.ems.employee_management_system.repository;

import com.ems.employee_management_system.entity.Role;
import com.ems.employee_management_system.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findByStatusIgnoreCase(String status);

    long countByStatusIgnoreCase(String status);

    boolean existsByRole(Role role);

    long countByRole(Role role);

    List<User> findByRole(Role role);
}