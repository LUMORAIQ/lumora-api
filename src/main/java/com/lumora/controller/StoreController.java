package com.lumora.controller;

import com.lumora.dto.StoreRequestDTO;
import com.lumora.dto.StoreResponseDTO;
import com.lumora.entity.Company;
import com.lumora.entity.Store;
import com.lumora.service.StoreService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/stores")
public class StoreController {

    private final StoreService storeService;

    public StoreController(StoreService storeService) {
        this.storeService = storeService;
    }

    @GetMapping
    public ResponseEntity<List<StoreResponseDTO>> findAll() {
        List<StoreResponseDTO> response =
                storeService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoreResponseDTO> findById(@PathVariable Long id) {
        return storeService
                .findById(id)
                .map(store -> ResponseEntity.ok(toResponseDTO(store)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<StoreResponseDTO> create(
            @jakarta.validation.Valid @RequestBody StoreRequestDTO request) {

        Store store = new Store();

        store.setName(request.getName());
        store.setCity(request.getCity());
        store.setCountry(request.getCountry());
        store.setAddress(request.getAddress());
        store.setActive(request.getActive());
        store.setCreatedAt(LocalDateTime.now());

        Company company = new Company();
        company.setId(request.getCompanyId());
        store.setCompany(company);

        return ResponseEntity.ok(toResponseDTO(storeService.save(store)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StoreResponseDTO> update(
            @PathVariable Long id, @jakarta.validation.Valid @RequestBody StoreRequestDTO request) {

        return storeService
                .findById(id)
                .map(
                        store -> {
                            store.setName(request.getName());
                            store.setCity(request.getCity());
                            store.setCountry(request.getCountry());
                            store.setAddress(request.getAddress());
                            store.setActive(request.getActive());

                            Company company = new Company();
                            company.setId(request.getCompanyId());
                            store.setCompany(company);

                            return ResponseEntity.ok(toResponseDTO(storeService.save(store)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return storeService
                .findById(id)
                .map(
                        store -> {
                            storeService.deleteById(id);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private StoreResponseDTO toResponseDTO(Store store) {
        StoreResponseDTO response = new StoreResponseDTO();

        response.setId(store.getId());
        response.setName(store.getName());
        response.setCity(store.getCity());
        response.setCountry(store.getCountry());
        response.setAddress(store.getAddress());
        response.setActive(store.getActive());
        response.setCreatedAt(store.getCreatedAt());

        if (store.getCompany() != null) {
            response.setCompanyId(store.getCompany().getId());
        }

        return response;
    }
}
