package com.lumora.service;

import com.lumora.dto.InventoryRequestDTO;
import com.lumora.entity.Inventory;
import com.lumora.entity.InventoryMovement;
import com.lumora.repository.*;
import com.lumora.security.TenantContext;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryService {
    private final InventoryRepository repository;
    private final InventoryMovementRepository movements;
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

    @Transactional(readOnly = true)
    public List<InventoryMovement> history() {
        return movements.findAllByCompanyIdOrderByOccurredAtDescIdDesc(tenant.companyId());
    }

    public Inventory save(Long id, InventoryRequestDTO request) {
        Long company = tenant.companyId();
        Inventory entity =
                id == null
                        ? new Inventory()
                        : repository.lockForUpdate(id, company).orElseThrow(TenantErrors::missing);
        if (id != null
                && (!entity.getStore().getId().equals(request.getStoreId())
                        || !entity.getProduct().getId().equals(request.getProductId())))
            throw TenantErrors.invalid(
                    "La tienda y el producto no pueden cambiarse en un registro de stock"
                        + " existente.");
        int before = id == null ? 0 : entity.getQuantity();
        entity.setStore(
                stores.findByIdAndCompany_Id(request.getStoreId(), company)
                        .orElseThrow(TenantErrors::missing));
        entity.setProduct(
                products.findByIdAndCompany_Id(request.getProductId(), company)
                        .orElseThrow(TenantErrors::missing));
        if (request.getMaximumStock() < request.getMinimumStock())
            throw TenantErrors.invalid("El stock máximo debe ser mayor o igual al mínimo.");
        entity.setQuantity(request.getQuantity());
        entity.setMinimumStock(request.getMinimumStock());
        entity.setMaximumStock(request.getMaximumStock());
        entity.setStatus(
                entity.getQuantity() < entity.getMinimumStock()
                        ? "LOW"
                        : entity.getQuantity() > entity.getMaximumStock() ? "EXCESS" : "OK");
        entity.setUpdatedAt(LocalDateTime.now());
        Inventory saved = repository.saveAndFlush(entity);
        int after = saved.getQuantity();
        if (id == null || before != after) {
            String type = id == null ? "OPENING" : after > before ? "IN" : "OUT";
            String reason =
                    request.getReason() == null || request.getReason().isBlank()
                            ? (id == null ? "Saldo inicial" : "Ajuste de existencias")
                            : request.getReason().strip();
            movements.save(
                    InventoryMovement.record(
                            saved, before, after, type, reason, tenant.user().getEmail()));
        }
        return saved;
    }

    public void deleteById(Long id) {
        Inventory entity =
                repository.lockForUpdate(id, tenant.companyId()).orElseThrow(TenantErrors::missing);
        movements.save(
                InventoryMovement.record(
                        entity,
                        entity.getQuantity(),
                        0,
                        "CLOSED",
                        "Registro de existencias eliminado",
                        tenant.user().getEmail()));
        repository.delete(entity);
    }
}
