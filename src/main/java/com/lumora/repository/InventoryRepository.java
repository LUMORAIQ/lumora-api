package com.lumora.repository;

import com.lumora.entity.Inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    java.util.List<Inventory> findAllByStore_Company_Id(Long companyId);

    java.util.Optional<Inventory> findByIdAndStore_Company_Id(Long id, Long companyId);

    @org.springframework.data.jpa.repository.Lock(
            jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query(
            "select i from Inventory i where i.id = :id and i.store.company.id = :companyId")
    java.util.Optional<Inventory> lockForUpdate(
            @org.springframework.data.repository.query.Param("id") Long id,
            @org.springframework.data.repository.query.Param("companyId") Long companyId);
}
