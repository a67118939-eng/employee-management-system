package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.entity.Attendance;
import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.service.AttendanceService;
import com.ems.employee_management_system.service.EmployeeService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final EmployeeService employeeService;

    public AttendanceController(AttendanceService attendanceService, EmployeeService employeeService) {
        this.attendanceService = attendanceService;
        this.employeeService = employeeService;
    }

    @PostMapping("/clock-in/{employeeId}")
    @PreAuthorize("hasRole('HR')")
    public Map<String, Object> clockIn(@PathVariable Long employeeId) {
        Attendance attendance = attendanceService.clockIn(employeeId);
        return mapToDto(attendance);
    }

    @PostMapping("/clock-out/{attendanceId}")
    @PreAuthorize("hasRole('HR')")
    public Map<String, Object> clockOut(@PathVariable Long attendanceId) {
        Attendance attendance = attendanceService.clockOut(attendanceId);
        return mapToDto(attendance);
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HR')")
    public List<Map<String, Object>> getAttendanceForEmployee(@PathVariable Long employeeId) {
        return attendanceService.getAttendanceByEmployee(employeeId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public List<Map<String, Object>> getMyAttendance(Principal principal) {
        Employee employee = employeeService.findByUsername(principal.getName());
        return attendanceService.getAttendanceByEmployee(employee.getId()).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private Map<String, Object> mapToDto(Attendance a) {
        return Map.of(
            "id", a.getId(),
            "employeeId", a.getEmployee().getId(),
            "clockInTime", a.getClockInTime() != null ? a.getClockInTime().toString() : "",
            "clockOutTime", a.getClockOutTime() != null ? a.getClockOutTime().toString() : "",
            "status", a.getStatus() != null ? a.getStatus() : ""
        );
    }
}
