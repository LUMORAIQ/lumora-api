package com.lumora.repository;

import com.lumora.entity.Product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    java.util.List<Product> findAllByCompany_Id(Long companyId);

    java.util.Optional<Product> findByIdAndCompany_Id(Long id, Long companyId);
}
