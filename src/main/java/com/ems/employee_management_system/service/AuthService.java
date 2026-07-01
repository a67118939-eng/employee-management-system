package com.ems.employee_management_system.service;

import com.ems.employee_management_system.dto.LoginRequest;
import com.ems.employee_management_system.dto.RegisterRequest;

public interface AuthService {

    String register(RegisterRequest request);

    String login(LoginRequest request);
}