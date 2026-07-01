package com.ems.employee_management_system.repository;

import com.ems.employee_management_system.entity.Position;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PositionRepository extends JpaRepository<Position, Long> {
}
