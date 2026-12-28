package com.lumora.service;

import com.lumora.entity.SaleItem;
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
public class SaleItemService {
    private final SaleItemRepository repository;
    private final TenantContext tenant;
    private final SaleRepository sales;
    private final ProductRepository products;

    @Transactional(readOnly = true)
    public List<SaleItem> findAll() {
        return repository.findAllBySale_Store_Company_Id(tenant.companyId());
    }

    @Transactional(readOnly = true)
    public Optional<SaleItem> findById(Long id) {
        return repository.findByIdAndSale_Store_Company_Id(id, tenant.companyId());
    }

    public SaleItem save(SaleItem entity) {
        if (entity.getId() != null && findById(entity.getId()).isEmpty())
            throw TenantErrors.missing();
        entity.setSale(
                sales.findByIdAndStore_Company_Id(entity.getSale().getId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing));
        entity.setProduct(
                products.findByIdAndCompany_Id(entity.getProduct().getId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing));
        return repository.save(entity);
    }

    public void deleteById(Long id) {
        if (findById(id).isEmpty()) throw TenantErrors.missing();
        repository.deleteById(id);
    }
}
