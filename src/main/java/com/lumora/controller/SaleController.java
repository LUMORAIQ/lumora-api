package com.lumora.controller;

import com.lumora.dto.SaleRequestDTO;
import com.lumora.dto.SaleResponseDTO;
import com.lumora.entity.Sale;
import com.lumora.entity.Store;
import com.lumora.service.SaleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @GetMapping
    public ResponseEntity<List<SaleResponseDTO>> findAll() {
        List<SaleResponseDTO> response = saleService.findAll()
                .stream()
                .map(this::toResponseDTO)
                .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SaleResponseDTO> findById(@PathVariable Long id) {
        return saleService.findById(id)
                .map(sale -> ResponseEntity.ok(toResponseDTO(sale)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<SaleResponseDTO> create(
            @RequestBody SaleRequestDTO request) {

        Sale sale = new Sale();

        sale.setSaleDate(request.getSaleDate());
        sale.setSaleType(request.getSaleType());
        sale.setPaymentMethod(request.getPaymentMethod());
        sale.setSubtotal(request.getSubtotal());
        sale.setTax(request.getTax());
        sale.setTotal(request.getTotal());
        sale.setCreatedAt(LocalDateTime.now());

        Store store = new Store();
        store.setId(request.getStoreId());
        sale.setStore(store);

        return ResponseEntity.ok(
                toResponseDTO(saleService.save(sale))
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<SaleResponseDTO> update(
            @PathVariable Long id,
            @RequestBody SaleRequestDTO request) {

        return saleService.findById(id)
                .map(sale -> {

                    sale.setSaleDate(request.getSaleDate());
                    sale.setSaleType(request.getSaleType());
                    sale.setPaymentMethod(request.getPaymentMethod());
                    sale.setSubtotal(request.getSubtotal());
                    sale.setTax(request.getTax());
                    sale.setTotal(request.getTotal());

                    Store store = new Store();
                    store.setId(request.getStoreId());
                    sale.setStore(store);

                    return ResponseEntity.ok(
                            toResponseDTO(saleService.save(sale))
                    );
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return saleService.findById(id)
                .map(sale -> {
                    saleService.deleteById(id);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private SaleResponseDTO toResponseDTO(Sale sale) {
        SaleResponseDTO response = new SaleResponseDTO();

        response.setId(sale.getId());
        response.setSaleDate(sale.getSaleDate());
        response.setSaleType(sale.getSaleType());
        response.setPaymentMethod(sale.getPaymentMethod());
        response.setSubtotal(sale.getSubtotal());
        response.setTax(sale.getTax());
        response.setTotal(sale.getTotal());
        response.setCreatedAt(sale.getCreatedAt());

        if (sale.getStore() != null) {
            response.setStoreId(sale.getStore().getId());
        }

        return response;
    }
}
