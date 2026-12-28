package com.lumora.repository;

import com.lumora.entity.Supplier;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    java.util.List<Supplier> findAllByCompany_Id(Long companyId);

    java.util.Optional<Supplier> findByIdAndCompany_Id(Long id, Long companyId);
}
