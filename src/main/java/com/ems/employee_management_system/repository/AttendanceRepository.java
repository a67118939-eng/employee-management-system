package com.ems.employee_management_system.repository;

import com.ems.employee_management_system.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    List<Attendance> findByEmployeeId(Long employeeId);

    long countByStatusIgnoreCase(String status);
}