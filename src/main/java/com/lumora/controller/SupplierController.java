package com.lumora.controller;

import com.lumora.dto.SupplierRequestDTO;
import com.lumora.dto.SupplierResponseDTO;
import com.lumora.entity.Company;
import com.lumora.entity.Supplier;
import com.lumora.service.SupplierService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    public ResponseEntity<List<SupplierResponseDTO>> findAll() {
        List<SupplierResponseDTO> response =
                supplierService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SupplierResponseDTO> findById(@PathVariable Long id) {
        return supplierService
                .findById(id)
                .map(supplier -> ResponseEntity.ok(toResponseDTO(supplier)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<SupplierResponseDTO> create(
            @jakarta.validation.Valid @RequestBody SupplierRequestDTO request) {

        Supplier supplier = new Supplier();

        supplier.setName(request.getName());
        supplier.setContactName(request.getContactName());
        supplier.setEmail(request.getEmail());
        supplier.setPhone(request.getPhone());
        supplier.setCountry(request.getCountry());
        supplier.setActive(request.getActive());
        supplier.setCreatedAt(LocalDateTime.now());

        Company company = new Company();
        company.setId(request.getCompanyId());
        supplier.setCompany(company);

        return ResponseEntity.ok(toResponseDTO(supplierService.save(supplier)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SupplierResponseDTO> update(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody SupplierRequestDTO request) {

        return supplierService
                .findById(id)
                .map(
                        supplier -> {
                            supplier.setName(request.getName());
                            supplier.setContactName(request.getContactName());
                            supplier.setEmail(request.getEmail());
                            supplier.setPhone(request.getPhone());
                            supplier.setCountry(request.getCountry());
                            supplier.setActive(request.getActive());

                            Company company = new Company();
                            company.setId(request.getCompanyId());
                            supplier.setCompany(company);

                            return ResponseEntity.ok(toResponseDTO(supplierService.save(supplier)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return supplierService
                .findById(id)
                .map(
                        supplier -> {
                            supplierService.deleteById(id);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private SupplierResponseDTO toResponseDTO(Supplier supplier) {
        SupplierResponseDTO response = new SupplierResponseDTO();

        response.setId(supplier.getId());
        response.setName(supplier.getName());
        response.setContactName(supplier.getContactName());
        response.setEmail(supplier.getEmail());
        response.setPhone(supplier.getPhone());
        response.setCountry(supplier.getCountry());
        response.setActive(supplier.getActive());
        response.setCreatedAt(supplier.getCreatedAt());

        if (supplier.getCompany() != null) {
            response.setCompanyId(supplier.getCompany().getId());
        }

        return response;
    }
}
