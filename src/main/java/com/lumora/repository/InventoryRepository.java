package com.lumora.repository;

import com.lumora.entity.Inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    java.util.List<Inventory> findAllByStore_Company_Id(Long companyId);

    java.util.Optional<Inventory> findByIdAndStore_Company_Id(Long id, Long companyId);
}
