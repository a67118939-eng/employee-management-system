package com.ems.employee_management_system.service;

import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.entity.LeaveRequest;
import com.ems.employee_management_system.repository.EmployeeRepository;
import com.ems.employee_management_system.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveRequestService(LeaveRequestRepository leaveRequestRepository, EmployeeRepository employeeRepository) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
    }

    public LeaveRequest requestLeave(Long employeeId, LocalDate startDate, LocalDate endDate, String reason) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        
        LeaveRequest req = new LeaveRequest();
        req.setEmployee(employee);
        req.setStartDate(startDate);
        req.setEndDate(endDate);
        req.setReason(reason);
        req.setStatus("PENDING");
        return leaveRequestRepository.save(req);
    }

    public LeaveRequest updateLeaveStatus(Long id, String status) {
        LeaveRequest req = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Request not found"));
        req.setStatus(status);
        return leaveRequestRepository.save(req);
    }

    public List<LeaveRequest> getAllRequests() {
        return leaveRequestRepository.findAll();
    }
}
