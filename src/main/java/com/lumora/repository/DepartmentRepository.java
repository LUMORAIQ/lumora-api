package com.lumora.repository;

import com.lumora.entity.Department;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {
    java.util.List<Department> findAllByCompany_Id(Long companyId);

    java.util.Optional<Department> findByIdAndCompany_Id(Long id, Long companyId);
}
