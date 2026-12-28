package com.lumora.repository;

import com.lumora.entity.Company;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    java.util.Optional<Company> findByTaxId(String taxId);
}
