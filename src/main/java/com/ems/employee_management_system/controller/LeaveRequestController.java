package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.entity.LeaveRequest;
import com.ems.employee_management_system.service.EmployeeService;
import com.ems.employee_management_system.service.LeaveRequestService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/leave")
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;
    private final EmployeeService employeeService;

    public LeaveRequestController(LeaveRequestService leaveRequestService, EmployeeService employeeService) {
        this.leaveRequestService = leaveRequestService;
        this.employeeService = employeeService;
    }

    @PostMapping("/request")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Map<String, Object> requestLeave(Principal principal, @RequestBody Map<String, String> payload) {
        Employee employee = employeeService.findByUsername(principal.getName());
        LocalDate startDate = LocalDate.parse(payload.get("startDate"));
        LocalDate endDate = LocalDate.parse(payload.get("endDate"));
        String reason = payload.get("reason");
        
        LeaveRequest req = leaveRequestService.requestLeave(employee.getId(), startDate, endDate, reason);
        return mapToDto(req);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('HR')")
    public Map<String, Object> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        // payload should contain "status": "APPROVED" or "REJECTED"
        LeaveRequest req = leaveRequestService.updateLeaveStatus(id, payload.get("status").toUpperCase());
        return mapToDto(req);
    }

    @GetMapping
    @PreAuthorize("hasRole('HR')")
    public List<Map<String, Object>> getAll() {
        return leaveRequestService.getAllRequests().stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public List<Map<String, Object>> getMyLeaves(Principal principal) {
        Employee employee = employeeService.findByUsername(principal.getName());
        return leaveRequestService.getAllRequests().stream()
                .filter(r -> r.getEmployee().getId().equals(employee.getId()))
                .map(this::mapToDto).collect(Collectors.toList());
    }

    private Map<String, Object> mapToDto(LeaveRequest r) {
        return Map.of(
            "id", r.getId(),
            "employeeId", r.getEmployee().getId(),
            "employeeName", r.getEmployee().getFirstName() + " " + r.getEmployee().getLastName(),
            "startDate", r.getStartDate().toString(),
            "endDate", r.getEndDate().toString(),
            "reason", r.getReason(),
            "status", r.getStatus()
        );
    }
}
