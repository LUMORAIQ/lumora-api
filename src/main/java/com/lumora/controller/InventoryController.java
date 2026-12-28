package com.lumora.controller;

import com.lumora.dto.InventoryRequestDTO;
import com.lumora.dto.InventoryResponseDTO;
import com.lumora.entity.Inventory;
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

        return ResponseEntity.ok(toResponseDTO(inventoryService.save(null, request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryResponseDTO> update(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody InventoryRequestDTO request) {
        return ResponseEntity.ok(toResponseDTO(inventoryService.save(id, request)));
    }

    @GetMapping("/movements")
    public List<MovementResponse> history() {
        return inventoryService.history().stream()
                .map(
                        m ->
                                new MovementResponse(
                                        m.getId(),
                                        m.getInventoryId(),
                                        m.getStore(),
                                        m.getProduct(),
                                        m.getPreviousQuantity(),
                                        m.getCurrentQuantity(),
                                        m.getDelta(),
                                        m.getMovementType(),
                                        m.getReason(),
                                        m.getActor(),
                                        m.getOccurredAt()))
                .toList();
    }

    public record MovementResponse(
            Long id,
            Long inventoryId,
            String store,
            String product,
            int previousQuantity,
            int currentQuantity,
            int delta,
            String movementType,
            String reason,
            String actor,
            LocalDateTime occurredAt) {}

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        inventoryService.deleteById(id);
        return ResponseEntity.noContent().build();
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
