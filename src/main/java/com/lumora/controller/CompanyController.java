package com.lumora.controller;

import com.lumora.dto.CompanyRequestDTO;
import com.lumora.dto.CompanyResponseDTO;
import com.lumora.entity.Company;
import com.lumora.service.CompanyService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping
    public ResponseEntity<List<CompanyResponseDTO>> findAll() {
        List<CompanyResponseDTO> response =
                companyService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompanyResponseDTO> findById(@PathVariable Long id) {
        return companyService
                .findById(id)
                .map(company -> ResponseEntity.ok(toResponseDTO(company)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<CompanyResponseDTO> create(
            @jakarta.validation.Valid @RequestBody CompanyRequestDTO request) {

        Company company = new Company();

        company.setName(request.getName());
        company.setLegalName(request.getLegalName());
        company.setTaxId(request.getTaxId());
        company.setIndustry(request.getIndustry());
        company.setCountry(request.getCountry());
        company.setCreatedAt(LocalDateTime.now());

        return ResponseEntity.ok(toResponseDTO(companyService.save(company)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompanyResponseDTO> update(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody CompanyRequestDTO request) {

        return companyService
                .findById(id)
                .map(
                        company -> {
                            company.setName(request.getName());
                            company.setLegalName(request.getLegalName());
                            company.setTaxId(request.getTaxId());
                            company.setIndustry(request.getIndustry());
                            company.setCountry(request.getCountry());

                            return ResponseEntity.ok(toResponseDTO(companyService.save(company)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return companyService
                .findById(id)
                .map(
                        company -> {
                            companyService.deleteById(id);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private CompanyResponseDTO toResponseDTO(Company company) {
        CompanyResponseDTO response = new CompanyResponseDTO();

        response.setId(company.getId());
        response.setName(company.getName());
        response.setLegalName(company.getLegalName());
        response.setTaxId(company.getTaxId());
        response.setIndustry(company.getIndustry());
        response.setCountry(company.getCountry());
        response.setCreatedAt(company.getCreatedAt());

        return response;
    }
}
