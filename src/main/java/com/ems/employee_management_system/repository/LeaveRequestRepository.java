package com.ems.employee_management_system.repository;

import com.ems.employee_management_system.entity.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeId(Long employeeId);

    long countByStatusIgnoreCase(String status);
}