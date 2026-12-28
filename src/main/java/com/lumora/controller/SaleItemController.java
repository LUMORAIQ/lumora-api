package com.lumora.controller;

import com.lumora.dto.SaleItemResponseDTO;
import com.lumora.entity.SaleItem;
import com.lumora.service.SaleItemService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sale-items")
public class SaleItemController {

    private final SaleItemService saleItemService;

    public SaleItemController(SaleItemService saleItemService) {
        this.saleItemService = saleItemService;
    }

    @GetMapping
    public ResponseEntity<List<SaleItemResponseDTO>> findAll() {
        List<SaleItemResponseDTO> response =
                saleItemService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SaleItemResponseDTO> findById(@PathVariable Long id) {
        return saleItemService
                .findById(id)
                .map(item -> ResponseEntity.ok(toResponseDTO(item)))
                .orElse(ResponseEntity.notFound().build());
    }

    private SaleItemResponseDTO toResponseDTO(SaleItem item) {
        SaleItemResponseDTO response = new SaleItemResponseDTO();

        response.setId(item.getId());
        response.setQuantity(item.getQuantity());
        response.setUnitPrice(item.getUnitPrice());
        response.setDiscount(item.getDiscount());
        response.setTax(item.getTax());
        response.setTotal(item.getTotal());

        if (item.getSale() != null) {
            response.setSaleId(item.getSale().getId());
        }

        if (item.getProduct() != null) {
            response.setProductId(item.getProduct().getId());
        }

        return response;
    }
}
