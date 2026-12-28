package com.lumora.service;

import com.lumora.entity.Product;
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
public class ProductService {
    private final ProductRepository repository;
    private final TenantContext tenant;
    private final CompanyRepository companies;
    private final SupplierRepository suppliers;

    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return repository.findAllByCompany_Id(tenant.companyId());
    }

    @Transactional(readOnly = true)
    public Optional<Product> findById(Long id) {
        return repository.findByIdAndCompany_Id(id, tenant.companyId());
    }

    public Product save(Product entity) {
        if (entity.getId() != null && findById(entity.getId()).isEmpty())
            throw TenantErrors.missing();
        tenant.requireCompany(entity.getCompany().getId());
        entity.setCompany(companies.findById(tenant.companyId()).orElseThrow());
        entity.setSupplier(
                suppliers
                        .findByIdAndCompany_Id(entity.getSupplier().getId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing));
        return repository.save(entity);
    }

    public void deleteById(Long id) {
        if (findById(id).isEmpty()) throw TenantErrors.missing();
        repository.deleteById(id);
    }
}
