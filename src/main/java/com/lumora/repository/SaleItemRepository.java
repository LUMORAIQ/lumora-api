package com.lumora.repository;

import com.lumora.entity.SaleItem;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    java.util.List<SaleItem> findAllBySale_Store_Company_Id(Long companyId);

    java.util.Optional<SaleItem> findByIdAndSale_Store_Company_Id(Long id, Long companyId);
}
