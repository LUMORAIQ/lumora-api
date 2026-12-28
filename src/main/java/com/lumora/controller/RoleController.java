package com.lumora.controller;

import com.lumora.dto.RoleRequestDTO;
import com.lumora.dto.RoleResponseDTO;
import com.lumora.entity.Role;
import com.lumora.service.RoleService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    public ResponseEntity<List<RoleResponseDTO>> findAll() {
        List<RoleResponseDTO> response =
                roleService.findAll().stream().map(this::toResponseDTO).toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleResponseDTO> findById(@PathVariable Long id) {
        return roleService
                .findById(id)
                .map(role -> ResponseEntity.ok(toResponseDTO(role)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<RoleResponseDTO> create(
            @jakarta.validation.Valid @RequestBody RoleRequestDTO request) {

        Role role = new Role();

        role.setName(request.getName());
        role.setDescription(request.getDescription());
        role.setPermissions(request.getPermissions());
        role.setActive(request.getActive());
        role.setCreatedAt(LocalDateTime.now());

        return ResponseEntity.ok(toResponseDTO(roleService.save(role)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoleResponseDTO> update(
            @PathVariable Long id, @jakarta.validation.Valid @RequestBody RoleRequestDTO request) {

        return roleService
                .findById(id)
                .map(
                        role -> {
                            role.setName(request.getName());
                            role.setDescription(request.getDescription());
                            role.setPermissions(request.getPermissions());
                            role.setActive(request.getActive());

                            return ResponseEntity.ok(toResponseDTO(roleService.save(role)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        return roleService
                .findById(id)
                .map(
                        role -> {
                            roleService.deleteById(id);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private RoleResponseDTO toResponseDTO(Role role) {
        RoleResponseDTO response = new RoleResponseDTO();

        response.setId(role.getId());
        response.setName(role.getName());
        response.setDescription(role.getDescription());
        response.setPermissions(role.getPermissions());
        response.setActive(role.getActive());
        response.setCreatedAt(role.getCreatedAt());

        return response;
    }
}
