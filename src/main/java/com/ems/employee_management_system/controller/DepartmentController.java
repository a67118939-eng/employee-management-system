package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.dto.DepartmentDTO;
import com.ems.employee_management_system.entity.Department;
import com.ems.employee_management_system.mapper.DepartmentMapper;
import com.ems.employee_management_system.repository.EmployeeRepository;
import com.ems.employee_management_system.service.DepartmentService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/departments")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final DepartmentMapper departmentMapper;
    private final EmployeeRepository employeeRepository;

    public DepartmentController(DepartmentService departmentService,
                                DepartmentMapper departmentMapper,
                                EmployeeRepository employeeRepository) {

        this.departmentService = departmentService;
        this.departmentMapper = departmentMapper;
        this.employeeRepository = employeeRepository;
    }

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public DepartmentDTO createDepartment(@RequestBody DepartmentDTO departmentDTO) {

        Department department = departmentMapper.toEntity(departmentDTO);

        Department savedDepartment = departmentService.saveDepartment(department);

        long employeeCount = employeeRepository.countByDepartmentId(savedDepartment.getId());

        return departmentMapper.toDto(savedDepartment, employeeCount);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<DepartmentDTO> getAllDepartments() {

        return departmentService.getAllDepartments()
                .stream()
                .map(department -> {
                    long employeeCount = employeeRepository.countByDepartmentId(department.getId());
                    return departmentMapper.toDto(department, employeeCount);
                })
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public DepartmentDTO getDepartmentById(@PathVariable Long id) {

        Department department = departmentService.getDepartmentById(id);

        long employeeCount = employeeRepository.countByDepartmentId(department.getId());

        return departmentMapper.toDto(department, employeeCount);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public DepartmentDTO editDepartment(@PathVariable Long id,
                                        @RequestBody DepartmentDTO departmentDTO) {

        Department updatedDepartment = departmentMapper.toEntity(departmentDTO);

        Department savedDepartment = departmentService.updateDepartment(id, updatedDepartment);

        long employeeCount = employeeRepository.countByDepartmentId(savedDepartment.getId());

        return departmentMapper.toDto(savedDepartment, employeeCount);
    }

    @PatchMapping("/{id}/budget")
    @PreAuthorize("hasRole('MANAGER')")
    public DepartmentDTO updateBudget(@PathVariable Long id,
                                      @RequestBody DepartmentDTO departmentDTO) {

        Department savedDepartment = departmentService.updateBudget(id, departmentDTO.getBudget());

        long employeeCount = employeeRepository.countByDepartmentId(savedDepartment.getId());

        return departmentMapper.toDto(savedDepartment, employeeCount);
    }

    @PatchMapping("/{id}/hr/{hrUserId}")
    @PreAuthorize("hasRole('MANAGER')")
    public DepartmentDTO assignHr(@PathVariable Long id,
                                  @PathVariable Long hrUserId) {

        Department savedDepartment = departmentService.assignHr(id, hrUserId);

        long employeeCount = employeeRepository.countByDepartmentId(savedDepartment.getId());

        return departmentMapper.toDto(savedDepartment, employeeCount);
    }

    @PatchMapping("/employees/{employeeId}/move/{departmentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HR')")
    public DepartmentDTO moveEmployeeToDepartment(@PathVariable Long employeeId,
                                                  @PathVariable Long departmentId) {

        Department department = departmentService.moveEmployeeToDepartment(employeeId, departmentId);

        long employeeCount = employeeRepository.countByDepartmentId(department.getId());

        return departmentMapper.toDto(department, employeeCount);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public String deleteDepartment(@PathVariable Long id) {

        departmentService.deleteDepartment(id);

        return "Department deleted successfully";
    }
}