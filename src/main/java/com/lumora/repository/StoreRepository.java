package com.lumora.repository;

import com.lumora.entity.Store;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StoreRepository extends JpaRepository<Store, Long> {

    java.util.List<Store> findAllByCompany_Id(Long companyId);

    java.util.Optional<Store> findByIdAndCompany_Id(Long id, Long companyId);
}
