package com.lumora.service;

import com.lumora.entity.Role;
import com.lumora.repository.RoleRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public List<Role> findAll() {
        return roleRepository.findAll().stream()
                .filter(
                        r ->
                                java.util.Set.of("ADMIN", "MANAGER", "VIEWER").contains(r.getName())
                                        && Boolean.TRUE.equals(r.getActive()))
                .toList();
    }

    public Optional<Role> findById(Long id) {
        return roleRepository
                .findById(id)
                .filter(
                        r ->
                                java.util.Set.of("ADMIN", "MANAGER", "VIEWER").contains(r.getName())
                                        && Boolean.TRUE.equals(r.getActive()));
    }

    public Role save(Role role) {
        throw TenantErrors.forbidden("Roles are managed by the platform operator");
    }

    public void deleteById(Long id) {
        throw TenantErrors.forbidden("Roles are managed by the platform operator");
    }
}
