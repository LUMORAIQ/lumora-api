package com.lumora.controller;

import com.lumora.dto.SaleItemRequestDTO;
import com.lumora.dto.SaleItemResponseDTO;
import com.lumora.entity.Product;
import com.lumora.entity.Sale;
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
        List<SaleItemResponseDTO> response = saleItemService.findAll()
                .stream()
                .map(this::toResponseDTO)
                .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SaleItemResponseDTO> findById(@PathVariable Long id) {
        return saleItemService.findById(id)
                .map(item -> ResponseEntity.ok(toResponseDTO(item)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<SaleItemResponseDTO> create(
            @RequestBody SaleItemRequestDTO request) {

        SaleItem item = new SaleItem();

        item.setQuantity(request.getQuantity());
        item.setUnitPrice(request.getUnitPrice());
        item.setDiscount(request.getDiscount());
        item.setTax(request.getTax());
        item.setTotal(request.getTotal());

        Sale sale = new Sale();
        sale.setId(request.getSaleId());
        item.setSale(sale);

        Product product = new Product();
        product.setId(request.getProductId());
        item.setProduct(product);

        return ResponseEntity.ok(
                toResponseDTO(saleItemService.save(item))
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<SaleItemResponseDTO> update(
            @PathVariable Long id,
            @RequestBody SaleItemRequestDTO request) {

        return saleItemService.findById(id)
                .map(item -> {

                    item.setQuantity(request.getQuantity());
                    item.setUnitPrice(request.getUnitPrice());
                    item.setDiscount(request.getDiscount());
                    item.setTax(request.getTax());
                    item.setTotal(request.getTotal());

                    Sale sale = new Sale();
                    sale.setId(request.getSaleId());
                    item.setSale(sale);

                    Product product = new Product();
                    product.setId(request.getProductId());
                    item.setProduct(product);

                    return ResponseEntity.ok(
                            toResponseDTO(saleItemService.save(item))
                    );
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return saleItemService.findById(id)
                .map(item -> {
                    saleItemService.deleteById(id);
                    return ResponseEntity.noContent().<Void>build();
                })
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
