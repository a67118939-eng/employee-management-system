package com.ems.employee_management_system.config;

import com.ems.employee_management_system.service.DepartmentService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final DepartmentService departmentService;

    public DataSeeder(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @Override
    public void run(String... args) {
        departmentService.ensureApprovedAccountsDepartment();
    }
}