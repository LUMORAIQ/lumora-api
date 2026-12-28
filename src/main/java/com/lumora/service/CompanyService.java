package com.lumora.service;

import com.lumora.entity.Company;
import com.lumora.repository.*;
import com.lumora.security.TenantContext;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyService {
    private final CompanyRepository repository;
    private final TenantContext tenant;

    @Transactional(readOnly = true)
    public List<Company> findAll() {
        return repository.findById(tenant.companyId()).stream().toList();
    }

    @Transactional(readOnly = true)
    public Optional<Company> findById(Long id) {
        return id.equals(tenant.companyId()) ? repository.findById(id) : Optional.empty();
    }

    public Company save(Company entity) {
        if (entity.getId() == null)
            throw TenantErrors.forbidden("Company provisioning is an operator task");
        tenant.requireCompany(entity.getId());
        return repository.save(entity);
    }

    public void deleteById(Long id) {
        throw TenantErrors.forbidden("Company deletion requires operator review");
    }
}
