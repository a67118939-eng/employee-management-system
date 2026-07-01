package com.ems.employee_management_system.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class DashboardStatsDTO {

    private String role;

    private long totalEmployees;
    private long totalDepartments;
    private long pendingLeaveRequests;
    private long pendingAccounts;
    private double monthlyPayroll;
    private double averageSalary;
    private long attendanceRecords;
    private double attendanceRate;

    private Double mySalary;
    private Double myNetSalary;
    private String myDepartment;
    private String myProject;
    private long myLeaveRequests;
    private long myAttendanceRecords;

    private List<ChartItemDTO> employeesByDepartment = new ArrayList<>();
    private List<ChartItemDTO> payrollByDepartment = new ArrayList<>();
    private List<ChartItemDTO> leaveStatusCounts = new ArrayList<>();
    private List<ChartItemDTO> accountStatusCounts = new ArrayList<>();
    private List<ChartItemDTO> attendanceStatusCounts = new ArrayList<>();

    @Data
    public static class ChartItemDTO {
        private String label;
        private double value;

        public ChartItemDTO(String label, double value) {
            this.label = label;
            this.value = value;
        }
    }
}
