package com.ems.employee_management_system.repository;

import com.ems.employee_management_system.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    List<Employee> findByFirstNameContainingIgnoreCase(String name);

    Optional<Employee> findByUserUsername(String username);

    Optional<Employee> findByUserId(Long userId);

    long countByDepartmentId(Long departmentId);
}