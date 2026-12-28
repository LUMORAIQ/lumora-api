package com.lumora.repository;

import com.lumora.entity.Sale;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {

    java.util.List<Sale> findAllByStore_Company_Id(Long companyId);

    java.util.Optional<Sale> findByIdAndStore_Company_Id(Long id, Long companyId);

    java.util.List<Sale> findAllByStore_Company_IdAndSaleDateGreaterThanEqualAndSaleDateLessThan(
            Long companyId, java.time.LocalDateTime from, java.time.LocalDateTime to);
}
