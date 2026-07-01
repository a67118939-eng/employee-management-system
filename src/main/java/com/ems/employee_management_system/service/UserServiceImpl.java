package com.ems.employee_management_system.service;

import com.ems.employee_management_system.dto.RegisterRequest;
import com.ems.employee_management_system.dto.UserManagementDTO;
import com.ems.employee_management_system.entity.Employee;
import com.ems.employee_management_system.entity.Role;
import com.ems.employee_management_system.entity.User;
import com.ems.employee_management_system.repository.EmployeeRepository;
import com.ems.employee_management_system.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository,
                           EmployeeRepository employeeRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Override
    public List<User> getPendingUsers() {
        return userRepository.findByStatusIgnoreCase("PENDING");
    }

    @Override
    public User updateStatus(Long id, String status) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (status == null || status.isBlank()) {
            throw new RuntimeException("Status is required");
        }

        String normalizedStatus = status.toUpperCase();

        if (normalizedStatus.equals("REJECTED")) {
            deleteUser(id);
            return user;
        }

        if (!normalizedStatus.equals("ACTIVE") &&
                !normalizedStatus.equals("PENDING")) {
            throw new RuntimeException("Invalid status: " + status);
        }

        user.setStatus(normalizedStatus);

        return userRepository.save(user);
    }

    @Override
    public User createAdmin(RegisterRequest request) {

        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new RuntimeException("Admin username is required");
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new RuntimeException("Admin password is required");
        }

        if (userRepository.existsByRole(Role.ADMIN)) {
            throw new RuntimeException("Only one ADMIN account is allowed.");
        }

        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new RuntimeException("Username already exists");
        }

        User admin = new User();
        admin.setUsername(request.getUsername());
        admin.setPassword(passwordEncoder.encode(request.getPassword()));
        admin.setRole(Role.ADMIN);
        admin.setStatus("ACTIVE");

        return userRepository.save(admin);
    }

    @Override
    public void deleteAdmin(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() != Role.ADMIN) {
            throw new RuntimeException("This user is not ADMIN.");
        }

        deleteUser(id);
    }

    @Override
    public void deleteUser(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        employeeRepository.findByUserId(id).ifPresent(employee -> {
            employee.setUser(null);
            employeeRepository.save(employee);
        });

        userRepository.delete(user);
    }

    @Override
    public List<UserManagementDTO> getUsersForSystem() {

        return userRepository.findAll()
                .stream()
                .map(user -> {
                    Employee employee = employeeRepository.findByUserId(user.getId())
                            .orElse(null);

                    UserManagementDTO dto = new UserManagementDTO();

                    dto.setUserId(user.getId());
                    dto.setUsername(user.getUsername());
                    dto.setRole(user.getRole().name());
                    dto.setStatus(user.getStatus());
                    dto.setAccountJoinDate(user.getAccountJoinDate());

                    if (employee != null) {
                        dto.setEmployeeId(employee.getId());

                        String firstName = employee.getFirstName() == null ? "" : employee.getFirstName();
                        String lastName = employee.getLastName() == null ? "" : employee.getLastName();

                        dto.setFullName((firstName + " " + lastName).trim());
                        dto.setEmail(employee.getEmail());
                        dto.setAge(employee.getAge());
                        dto.setSalary(employee.getSalary());
                        dto.setPendingBonus(employee.getPendingBonus());
                        dto.setPendingDeduction(employee.getPendingDeduction());

                        double salary = employee.getSalary() == null ? 0.0 : employee.getSalary();
                        double bonus = employee.getPendingBonus() == null ? 0.0 : employee.getPendingBonus();
                        double deduction = employee.getPendingDeduction() == null ? 0.0 : employee.getPendingDeduction();

                        dto.setNetSalary(salary + bonus - deduction);

                        dto.setCurrentProject(employee.getCurrentProject());
                        dto.setDepartmentJoinDate(employee.getDepartmentJoinDate());

                        if (employee.getDepartment() != null) {
                            dto.setDepartmentName(employee.getDepartment().getName());
                        }
                    }

                    return dto;
                })
                .toList();
    }
}