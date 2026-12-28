package com.lumora.controller;

import com.lumora.dto.ProductRequestDTO;
import com.lumora.dto.ProductResponseDTO;
import com.lumora.entity.Company;
import com.lumora.entity.Product;
import com.lumora.entity.Supplier;
import com.lumora.service.ProductService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<List<ProductResponseDTO>> findAll() {
        List<ProductResponseDTO> response =
                productService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> findById(@PathVariable Long id) {
        return productService
                .findById(id)
                .map(product -> ResponseEntity.ok(toResponseDTO(product)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ProductResponseDTO> create(
            @jakarta.validation.Valid @RequestBody ProductRequestDTO request) {

        Product product = new Product();

        product.setSku(request.getSku());
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setCategory(
                request.getCategory() == null || request.getCategory().isBlank()
                        ? null
                        : request.getCategory().strip());
        product.setUnitPrice(request.getUnitPrice());
        product.setStatus(request.getStatus());
        product.setCreatedAt(LocalDateTime.now());

        Company company = new Company();
        company.setId(request.getCompanyId());
        product.setCompany(company);

        Supplier supplier = new Supplier();
        supplier.setId(request.getSupplierId());
        product.setSupplier(supplier);

        return ResponseEntity.ok(toResponseDTO(productService.save(product)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> update(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody ProductRequestDTO request) {

        return productService
                .findById(id)
                .map(
                        product -> {
                            product.setSku(request.getSku());
                            product.setName(request.getName());
                            product.setDescription(request.getDescription());
                            product.setCategory(
                                    request.getCategory() == null || request.getCategory().isBlank()
                                            ? null
                                            : request.getCategory().strip());
                            product.setUnitPrice(request.getUnitPrice());
                            product.setStatus(request.getStatus());

                            Company company = new Company();
                            company.setId(request.getCompanyId());
                            product.setCompany(company);

                            Supplier supplier = new Supplier();
                            supplier.setId(request.getSupplierId());
                            product.setSupplier(supplier);

                            return ResponseEntity.ok(toResponseDTO(productService.save(product)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return productService
                .findById(id)
                .map(
                        product -> {
                            productService.deleteById(id);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private ProductResponseDTO toResponseDTO(Product product) {
        ProductResponseDTO response = new ProductResponseDTO();

        response.setId(product.getId());
        response.setSku(product.getSku());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setCategory(product.getCategory());
        response.setUnitPrice(product.getUnitPrice());
        response.setStatus(product.getStatus());
        response.setCreatedAt(product.getCreatedAt());

        if (product.getCompany() != null) {
            response.setCompanyId(product.getCompany().getId());
        }

        if (product.getSupplier() != null) {
            response.setSupplierId(product.getSupplier().getId());
        }

        return response;
    }
}
