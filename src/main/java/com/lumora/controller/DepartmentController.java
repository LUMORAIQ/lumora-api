package com.lumora.controller;

import com.lumora.dto.DepartmentRequestDTO;
import com.lumora.dto.DepartmentResponseDTO;
import com.lumora.entity.Department;
import com.lumora.service.DepartmentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public ResponseEntity<List<DepartmentResponseDTO>> findAll() {
        List<DepartmentResponseDTO> response =
                departmentService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponseDTO> findById(@PathVariable Long id) {
        return departmentService
                .findById(id)
                .map(department -> ResponseEntity.ok(toResponseDTO(department)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<DepartmentResponseDTO> create(
            @jakarta.validation.Valid @RequestBody DepartmentRequestDTO request) {

        Department department = new Department();

        department.setName(request.getName());
        department.setDescription(request.getDescription());
        department.setCostCenter(request.getCostCenter());
        department.setActive(request.getActive());
        department.setCreatedAt(LocalDateTime.now());

        return ResponseEntity.ok(toResponseDTO(departmentService.save(department)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponseDTO> update(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody DepartmentRequestDTO request) {

        return departmentService
                .findById(id)
                .map(
                        department -> {
                            department.setName(request.getName());
                            department.setDescription(request.getDescription());
                            department.setCostCenter(request.getCostCenter());
                            department.setActive(request.getActive());

                            return ResponseEntity.ok(
                                    toResponseDTO(departmentService.save(department)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return departmentService
                .findById(id)
                .map(
                        department -> {
                            departmentService.deleteById(id);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private DepartmentResponseDTO toResponseDTO(Department department) {
        DepartmentResponseDTO response = new DepartmentResponseDTO();

        response.setId(department.getId());
        response.setName(department.getName());
        response.setDescription(department.getDescription());
        response.setCostCenter(department.getCostCenter());
        response.setActive(department.getActive());
        response.setCreatedAt(department.getCreatedAt());

        return response;
    }
}
