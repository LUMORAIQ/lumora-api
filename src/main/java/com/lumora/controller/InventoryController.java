package com.lumora.controller;

import com.lumora.dto.InventoryRequestDTO;
import com.lumora.dto.InventoryResponseDTO;
import com.lumora.entity.Inventory;
import com.lumora.entity.Product;
import com.lumora.entity.Store;
import com.lumora.service.InventoryService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public ResponseEntity<List<InventoryResponseDTO>> findAll() {
        List<InventoryResponseDTO> response =
                inventoryService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryResponseDTO> findById(@PathVariable Long id) {
        return inventoryService
                .findById(id)
                .map(inventory -> ResponseEntity.ok(toResponseDTO(inventory)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<InventoryResponseDTO> create(
            @jakarta.validation.Valid @RequestBody InventoryRequestDTO request) {

        Inventory inventory = new Inventory();

        inventory.setQuantity(request.getQuantity());
        inventory.setMinimumStock(request.getMinimumStock());
        inventory.setMaximumStock(request.getMaximumStock());
        inventory.setStatus(request.getStatus());
        inventory.setUpdatedAt(LocalDateTime.now());

        Store store = new Store();
        store.setId(request.getStoreId());
        inventory.setStore(store);

        Product product = new Product();
        product.setId(request.getProductId());
        inventory.setProduct(product);

        return ResponseEntity.ok(toResponseDTO(inventoryService.save(inventory)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryResponseDTO> update(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody InventoryRequestDTO request) {

        return inventoryService
                .findById(id)
                .map(
                        inventory -> {
                            inventory.setQuantity(request.getQuantity());
                            inventory.setMinimumStock(request.getMinimumStock());
                            inventory.setMaximumStock(request.getMaximumStock());
                            inventory.setStatus(request.getStatus());
                            inventory.setUpdatedAt(LocalDateTime.now());

                            Store store = new Store();
                            store.setId(request.getStoreId());
                            inventory.setStore(store);

                            Product product = new Product();
                            product.setId(request.getProductId());
                            inventory.setProduct(product);

                            return ResponseEntity.ok(
                                    toResponseDTO(inventoryService.save(inventory)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return inventoryService
                .findById(id)
                .map(
                        inventory -> {
                            inventoryService.deleteById(id);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private InventoryResponseDTO toResponseDTO(Inventory inventory) {
        InventoryResponseDTO response = new InventoryResponseDTO();

        response.setId(inventory.getId());
        response.setQuantity(inventory.getQuantity());
        response.setMinimumStock(inventory.getMinimumStock());
        response.setMaximumStock(inventory.getMaximumStock());
        response.setStatus(inventory.getStatus());
        response.setUpdatedAt(inventory.getUpdatedAt());

        if (inventory.getStore() != null) {
            response.setStoreId(inventory.getStore().getId());
        }

        if (inventory.getProduct() != null) {
            response.setProductId(inventory.getProduct().getId());
        }

        return response;
    }
}
