package com.lumora.repository;

import com.lumora.entity.InventoryMovement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    List<InventoryMovement> findAllByCompanyIdOrderByOccurredAtDescIdDesc(Long companyId);
}
