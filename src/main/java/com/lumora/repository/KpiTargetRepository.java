package com.lumora.repository;

import com.lumora.entity.KpiTarget;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KpiTargetRepository extends JpaRepository<KpiTarget, Long> {
    Optional<KpiTarget> findByCompany_IdAndPeriod(Long companyId, String period);
}
