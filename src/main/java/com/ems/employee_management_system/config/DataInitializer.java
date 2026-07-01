package com.ems.employee_management_system.config;

import com.ems.employee_management_system.entity.Role;
import com.ems.employee_management_system.entity.User;
import com.ems.employee_management_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ems.admin.username}")
    private String adminUsername;

    @Value("${ems.admin.password}")
    private String adminPassword;

    @Value("${ems.manager.username}")
    private String managerUsername;

    @Value("${ems.manager.password}")
    private String managerPassword;

    public DataInitializer(UserRepository userRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        if (!userRepository.existsByRole(Role.MANAGER)) {
            User manager = new User();
            manager.setUsername(managerUsername);
            manager.setPassword(passwordEncoder.encode(managerPassword));
            manager.setRole(Role.MANAGER);
            manager.setStatus("ACTIVE");
            userRepository.save(manager);
        }

        if (!userRepository.existsByRole(Role.ADMIN)) {
            User admin = new User();
            admin.setUsername(adminUsername);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            admin.setStatus("ACTIVE");
            userRepository.save(admin);
        }
    }
}
