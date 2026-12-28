package com.lumora.service;

import com.lumora.entity.Supplier;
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
public class SupplierService {
    private final SupplierRepository repository;
    private final TenantContext tenant;
    private final CompanyRepository companies;

    @Transactional(readOnly = true)
    public List<Supplier> findAll() {
        return repository.findAllByCompany_Id(tenant.companyId());
    }

    @Transactional(readOnly = true)
    public Optional<Supplier> findById(Long id) {
        return repository.findByIdAndCompany_Id(id, tenant.companyId());
    }

    public Supplier save(Supplier entity) {
        if (entity.getId() != null && findById(entity.getId()).isEmpty())
            throw TenantErrors.missing();
        tenant.requireCompany(entity.getCompany().getId());
        entity.setCompany(companies.findById(tenant.companyId()).orElseThrow());
        return repository.save(entity);
    }

    public void deleteById(Long id) {
        if (findById(id).isEmpty()) throw TenantErrors.missing();
        repository.deleteById(id);
    }
}
