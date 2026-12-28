package com.lumora.service;

import com.lumora.entity.Inventory;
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
public class InventoryService {
    private final InventoryRepository repository;
    private final TenantContext tenant;
    private final StoreRepository stores;
    private final ProductRepository products;

    @Transactional(readOnly = true)
    public List<Inventory> findAll() {
        return repository.findAllByStore_Company_Id(tenant.companyId());
    }

    @Transactional(readOnly = true)
    public Optional<Inventory> findById(Long id) {
        return repository.findByIdAndStore_Company_Id(id, tenant.companyId());
    }

    public Inventory save(Inventory entity) {
        if (entity.getId() != null && findById(entity.getId()).isEmpty())
            throw TenantErrors.missing();
        entity.setStore(
                stores.findByIdAndCompany_Id(entity.getStore().getId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing));
        entity.setProduct(
                products.findByIdAndCompany_Id(entity.getProduct().getId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing));
        if (entity.getMaximumStock() < entity.getMinimumStock())
            throw TenantErrors.invalid("Maximum stock must be at least minimum stock");
        entity.setStatus(
                entity.getQuantity() < entity.getMinimumStock()
                        ? "LOW"
                        : entity.getQuantity() > entity.getMaximumStock() ? "EXCESS" : "OK");
        return repository.save(entity);
    }

    public void deleteById(Long id) {
        if (findById(id).isEmpty()) throw TenantErrors.missing();
        repository.deleteById(id);
    }
}
