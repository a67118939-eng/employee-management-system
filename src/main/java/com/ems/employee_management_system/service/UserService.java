package com.ems.employee_management_system.service;

import com.ems.employee_management_system.dto.RegisterRequest;
import com.ems.employee_management_system.dto.UserManagementDTO;
import com.ems.employee_management_system.entity.User;

import java.util.List;

public interface UserService {

    User findByUsername(String username);

    List<User> getPendingUsers();

    User updateStatus(Long id, String status);

    User createAdmin(RegisterRequest request);

    void deleteAdmin(Long id);

    void deleteUser(Long id);

    List<UserManagementDTO> getUsersForSystem();
}