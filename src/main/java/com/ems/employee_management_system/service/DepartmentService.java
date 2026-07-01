package com.ems.employee_management_system.service;

import com.ems.employee_management_system.entity.Department;
import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.entity.Role;
import com.ems.employee_management_system.entity.User;
import com.ems.employee_management_system.repository.DepartmentRepository;
import com.ems.employee_management_system.repository.EmployeeRepository;
import com.ems.employee_management_system.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class DepartmentService {

    public static final String APPROVED_ACCOUNTS_DEPARTMENT = "Approved Accounts";

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;

    public DepartmentService(DepartmentRepository departmentRepository,
                             EmployeeRepository employeeRepository,
                             UserRepository userRepository) {

        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
    }

    public Department saveDepartment(Department department) {

        if (department.getName() == null || department.getName().isBlank()) {
            throw new IllegalArgumentException("Department name is required");
        }

        if (APPROVED_ACCOUNTS_DEPARTMENT.equalsIgnoreCase(department.getName())) {
            throw new IllegalArgumentException("Approved Accounts department is created automatically");
        }

        department.setApprovedAccountsDepartment(false);

        if (department.getBudget() == null) {
            department.setBudget(0.0);
        }

        return departmentRepository.save(department);
    }

    public Department getDepartmentById(Long id) {

        return departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));
    }

    public List<Department> getAllDepartments() {

        ensureApprovedAccountsDepartment();

        return departmentRepository.findAll();
    }

    public Department updateDepartment(Long id, Department updatedDepartment) {

        Department department = getDepartmentById(id);

        if (isApprovedAccountsDepartment(department)) {
            throw new IllegalStateException("Approved Accounts department cannot be edited");
        }

        if (updatedDepartment.getName() != null && !updatedDepartment.getName().isBlank()) {
            department.setName(updatedDepartment.getName());
        }

        if (updatedDepartment.getBudget() != null) {
            department.setBudget(updatedDepartment.getBudget());
        }

        return departmentRepository.save(department);
    }

    public Department updateBudget(Long id, Double budget) {

        Department department = getDepartmentById(id);

        if (isApprovedAccountsDepartment(department)) {
            throw new IllegalStateException("Approved Accounts department does not have a budget");
        }

        if (budget == null || budget < 0) {
            throw new IllegalArgumentException("Budget must be zero or higher");
        }

        department.setBudget(budget);

        return departmentRepository.save(department);
    }

    public Department assignHr(Long departmentId, Long hrUserId) {

        Department department = getDepartmentById(departmentId);

        if (isApprovedAccountsDepartment(department)) {
            throw new IllegalStateException("Approved Accounts department cannot have HR");
        }

        User hrUser = userRepository.findById(hrUserId)
                .orElseThrow(() -> new IllegalArgumentException("HR user not found"));

        if (hrUser.getRole() != Role.HR) {
            throw new IllegalArgumentException("Assigned user must have HR role");
        }

        if (!"ACTIVE".equalsIgnoreCase(hrUser.getStatus())) {
            throw new IllegalArgumentException("Assigned HR must be ACTIVE");
        }

        department.setAssignedHr(hrUser);

        return departmentRepository.save(department);
    }

    public Department moveEmployeeToDepartment(Long employeeId, Long departmentId) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));

        if (isApprovedAccountsDepartment(department)) {
            throw new IllegalStateException("Do not move users into Approved Accounts manually");
        }

        employee.setDepartment(department);
        employee.setDepartmentJoinDate(LocalDate.now());

        employeeRepository.save(employee);

        return department;
    }

    public void deleteDepartment(Long id) {

        Department department = getDepartmentById(id);

        if (isApprovedAccountsDepartment(department)) {
            throw new IllegalStateException("Approved Accounts department cannot be deleted");
        }

        if (employeeRepository.countByDepartmentId(id) > 0) {
            throw new IllegalStateException("Move employees out of this department before deleting it");
        }

        departmentRepository.deleteById(id);
    }

    public Department ensureApprovedAccountsDepartment() {

        Department existing = departmentRepository.findByApprovedAccountsDepartmentTrue()
                .orElse(null);

        if (existing != null) {
            existing.setName(APPROVED_ACCOUNTS_DEPARTMENT);
            existing.setBudget(null);
            existing.setAssignedHr(null);
            existing.setApprovedAccountsDepartment(true);
            return departmentRepository.save(existing);
        }

        Department byName = departmentRepository.findByNameIgnoreCase(APPROVED_ACCOUNTS_DEPARTMENT)
                .orElse(null);

        if (byName != null) {
            byName.setBudget(null);
            byName.setAssignedHr(null);
            byName.setApprovedAccountsDepartment(true);
            return departmentRepository.save(byName);
        }

        Department department = new Department();

        department.setName(APPROVED_ACCOUNTS_DEPARTMENT);
        department.setBudget(null);
        department.setAssignedHr(null);
        department.setApprovedAccountsDepartment(true);

        return departmentRepository.save(department);
    }

    private boolean isApprovedAccountsDepartment(Department department) {

        return department != null &&
                department.getApprovedAccountsDepartment() != null &&
                department.getApprovedAccountsDepartment();
    }
}