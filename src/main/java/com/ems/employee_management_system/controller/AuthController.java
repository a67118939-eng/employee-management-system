package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.dto.AuthUserResponse;
import com.ems.employee_management_system.dto.LoginRequest;
import com.ems.employee_management_system.dto.RegisterRequest;
import com.ems.employee_management_system.dto.UserManagementDTO;
import com.ems.employee_management_system.entity.Role;
import com.ems.employee_management_system.entity.User;
import com.ems.employee_management_system.repository.UserRepository;
import com.ems.employee_management_system.service.JwtService;
import com.ems.employee_management_system.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserService userService,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public String login(@RequestBody LoginRequest request,
                        HttpServletResponse response) {

        User user = userRepository.findByUsername(request.getUsername())
                .orElse(null);

        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return "Invalid username or password";
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return "Account is not active. Please wait for approval.";
        }

        return jwtService.generateToken(user.getUsername(), user.getRole().name());
    }

    @PostMapping("/register")
    public Map<String, String> register(@RequestBody RegisterRequest request) {

        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new IllegalArgumentException("Username already exists");
        }

        Role role = parseRegisterRole(request.getRole());

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setStatus("PENDING");

        userRepository.save(user);

        return Map.of("message", "Registration successful. Pending approval.");
    }

    @GetMapping("/me")
    public AuthUserResponse me(Principal principal,
                               HttpServletResponse response) {

        if (principal == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return null;
        }

        User user = userRepository.findByUsername(principal.getName())
                .orElse(null);

        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return null;
        }

        return new AuthUserResponse(
                user.getUsername(),
                user.getRole().name()
        );
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<User> pendingAccounts() {
        return userService.getPendingUsers();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public User updateStatus(@PathVariable Long id,
                             @RequestBody Map<String, String> payload) {

        return userService.updateStatus(id, payload.get("status"));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<UserManagementDTO> getAllUsers() {
        return userService.getUsersForSystem();
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public Map<String, String> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return Map.of("message", "User deleted successfully.");
    }

    @PostMapping("/admin")
    @PreAuthorize("hasRole('MANAGER')")
    public User createAdmin(@RequestBody RegisterRequest request) {
        return userService.createAdmin(request);
    }

    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public Map<String, String> deleteAdmin(@PathVariable Long id) {
        userService.deleteAdmin(id);
        return Map.of("message", "Admin deleted successfully.");
    }

    private Role parseRegisterRole(String role) {

        if (role == null || role.isBlank()) {
            return Role.EMPLOYEE;
        }

        String normalizedRole = role.toUpperCase();

        if (normalizedRole.equals("HR")) {
            return Role.HR;
        }

        if (normalizedRole.equals("EMPLOYEE")) {
            return Role.EMPLOYEE;
        }

        throw new RuntimeException("Public registration is only allowed for EMPLOYEE or HR.");
    }
}