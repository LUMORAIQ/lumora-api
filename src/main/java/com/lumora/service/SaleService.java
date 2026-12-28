package com.lumora.service;

import com.lumora.entity.Sale;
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
public class SaleService {
    private final SaleRepository repository;
    private final TenantContext tenant;
    private final StoreRepository stores;

    @Transactional(readOnly = true)
    public List<Sale> findAll() {
        return repository.findAllByStore_Company_Id(tenant.companyId());
    }

    @Transactional(readOnly = true)
    public Optional<Sale> findById(Long id) {
        return repository.findByIdAndStore_Company_Id(id, tenant.companyId());
    }

    public Sale save(Sale entity) {
        if (entity.getId() != null && findById(entity.getId()).isEmpty())
            throw TenantErrors.missing();
        entity.setStore(
                stores.findByIdAndCompany_Id(entity.getStore().getId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing));
        if (entity.getTotal().compareTo(entity.getSubtotal().add(entity.getTax())) != 0)
            throw TenantErrors.invalid("Total must equal subtotal plus tax");
        return repository.save(entity);
    }

    public void deleteById(Long id) {
        if (findById(id).isEmpty()) throw TenantErrors.missing();
        repository.deleteById(id);
    }
}
