package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.entity.Department;
import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.entity.Role;
import com.ems.employee_management_system.entity.User;
import com.ems.employee_management_system.repository.AttendanceRepository;
import com.ems.employee_management_system.repository.DepartmentRepository;
import com.ems.employee_management_system.repository.EmployeeRepository;
import com.ems.employee_management_system.repository.LeaveRequestRepository;
import com.ems.employee_management_system.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AttendanceRepository attendanceRepository;

    public DashboardController(EmployeeRepository employeeRepository,
                               DepartmentRepository departmentRepository,
                               UserRepository userRepository,
                               LeaveRequestRepository leaveRequestRepository,
                               AttendanceRepository attendanceRepository) {

        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.attendanceRepository = attendanceRepository;
    }

    @GetMapping("/stats")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> getStats(Principal principal) {

        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() == Role.EMPLOYEE) {
            return buildEmployeeDashboard(user);
        }

        return buildCompanyDashboard(user);
    }

    private Map<String, Object> buildCompanyDashboard(User user) {

        Map<String, Object> stats = new HashMap<>();

        List<Employee> employees = employeeRepository.findAll();
        List<Department> departments = departmentRepository.findAll();

        long totalEmployees = employees.size();
        long totalDepartments = departments.size();

        double totalPayroll = employees.stream()
                .mapToDouble(this::calculateNetSalary)
                .sum();

        double averageSalary = totalEmployees > 0
                ? totalPayroll / totalEmployees
                : 0.0;

        long pendingLeaveRequests =
                leaveRequestRepository.countByStatusIgnoreCase("PENDING");

        long pendingAccounts =
                userRepository.countByStatusIgnoreCase("PENDING");

        long totalAttendanceRecords = attendanceRepository.count();

        long presentRecords =
                attendanceRepository.countByStatusIgnoreCase("PRESENT");

        double attendanceRate = totalEmployees > 0
                ? Math.min(100.0, (presentRecords * 100.0) / totalEmployees)
                : 0.0;

        stats.put("role", user.getRole().name());
        stats.put("totalEmployees", totalEmployees);
        stats.put("totalDepartments", totalDepartments);
        stats.put("totalPayroll", totalPayroll);
        stats.put("monthlyPayroll", totalPayroll);
        stats.put("averageSalary", averageSalary);
        stats.put("pendingLeaveRequests", pendingLeaveRequests);
        stats.put("pendingAccounts", pendingAccounts);
        stats.put("attendanceRecords", totalAttendanceRecords);
        stats.put("attendanceRate", attendanceRate);

        stats.put("employeesByDepartment", buildEmployeesByDepartment(departments));
        stats.put("payrollByDepartment", buildPayrollByDepartment(departments, employees));
        stats.put("leaveStatusCounts", buildLeaveStatusCounts());
        stats.put("accountStatusCounts", buildAccountStatusCounts());
        stats.put("attendanceStatusCounts", buildAttendanceStatusCounts());

        return stats;
    }

    private Map<String, Object> buildEmployeeDashboard(User user) {

        Map<String, Object> stats = new HashMap<>();

        Employee employee = employeeRepository.findByUserId(user.getId())
                .orElse(null);

        stats.put("role", user.getRole().name());

        if (employee == null) {
            stats.put("mySalary", 0.0);
            stats.put("myNetSalary", 0.0);
            stats.put("myDepartment", "-");
            stats.put("myProject", "-");
            stats.put("myLeaveRequests", 0);
            stats.put("myAttendanceRecords", 0);
            return stats;
        }

        stats.put("mySalary", employee.getSalary() == null ? 0.0 : employee.getSalary());
        stats.put("myNetSalary", calculateNetSalary(employee));
        stats.put("myProject", employee.getCurrentProject() == null ? "-" : employee.getCurrentProject());

        if (employee.getDepartment() != null) {
            stats.put("myDepartment", employee.getDepartment().getName());
        } else {
            stats.put("myDepartment", "-");
        }

        stats.put("myLeaveRequests", leaveRequestRepository.findByEmployeeId(employee.getId()).size());
        stats.put("myAttendanceRecords", attendanceRepository.findByEmployeeId(employee.getId()).size());

        return stats;
    }

    private List<Map<String, Object>> buildEmployeesByDepartment(List<Department> departments) {

        List<Map<String, Object>> list = new ArrayList<>();

        for (Department department : departments) {
            Map<String, Object> item = new HashMap<>();
            item.put("label", department.getName());
            item.put("value", employeeRepository.countByDepartmentId(department.getId()));
            list.add(item);
        }

        return list;
    }

    private List<Map<String, Object>> buildPayrollByDepartment(List<Department> departments,
                                                               List<Employee> employees) {

        List<Map<String, Object>> list = new ArrayList<>();

        for (Department department : departments) {

            double departmentPayroll = employees.stream()
                    .filter(employee -> employee.getDepartment() != null)
                    .filter(employee -> employee.getDepartment().getId().equals(department.getId()))
                    .mapToDouble(this::calculateNetSalary)
                    .sum();

            Map<String, Object> item = new HashMap<>();
            item.put("label", department.getName());
            item.put("value", departmentPayroll);
            list.add(item);
        }

        return list;
    }

    private List<Map<String, Object>> buildLeaveStatusCounts() {

        List<Map<String, Object>> list = new ArrayList<>();

        list.add(chartItem("Pending", leaveRequestRepository.countByStatusIgnoreCase("PENDING")));
        list.add(chartItem("Approved", leaveRequestRepository.countByStatusIgnoreCase("APPROVED")));
        list.add(chartItem("Rejected", leaveRequestRepository.countByStatusIgnoreCase("REJECTED")));

        return list;
    }

    private List<Map<String, Object>> buildAccountStatusCounts() {

        List<Map<String, Object>> list = new ArrayList<>();

        list.add(chartItem("Pending", userRepository.countByStatusIgnoreCase("PENDING")));
        list.add(chartItem("Active", userRepository.countByStatusIgnoreCase("ACTIVE")));

        return list;
    }

    private List<Map<String, Object>> buildAttendanceStatusCounts() {

        List<Map<String, Object>> list = new ArrayList<>();

        list.add(chartItem("Present", attendanceRepository.countByStatusIgnoreCase("PRESENT")));
        list.add(chartItem("Late", attendanceRepository.countByStatusIgnoreCase("LATE")));
        list.add(chartItem("Absent", attendanceRepository.countByStatusIgnoreCase("ABSENT")));

        return list;
    }

    private Map<String, Object> chartItem(String label, double value) {

        Map<String, Object> item = new HashMap<>();
        item.put("label", label);
        item.put("value", value);

        return item;
    }

    private double calculateNetSalary(Employee employee) {

        double salary = employee.getSalary() == null ? 0.0 : employee.getSalary();
        double bonus = employee.getPendingBonus() == null ? 0.0 : employee.getPendingBonus();
        double deduction = employee.getPendingDeduction() == null ? 0.0 : employee.getPendingDeduction();

        return salary + bonus - deduction;
    }
}
