package com.lumora.service;

import com.lumora.entity.User;
import com.lumora.repository.*;
import com.lumora.security.TenantContext;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private final UserRepository repository;
    private final TenantContext tenant;
    private final CompanyRepository companies;
    private final DepartmentRepository departments;
    private final RoleRepository roles;

    @Transactional(readOnly = true)
    public List<User> findAll() {
        return repository.findAllByCompany_Id(tenant.companyId());
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        return repository.findByIdAndCompany_Id(id, tenant.companyId());
    }

    public User save(User entity) {
        if (entity.getId() != null && findById(entity.getId()).isEmpty())
            throw TenantErrors.missing();
        tenant.requireCompany(entity.getCompany().getId());
        entity.setCompany(companies.findById(tenant.companyId()).orElseThrow());
        entity.setDepartment(
                departments
                        .findByIdAndCompany_Id(entity.getDepartment().getId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing));
        entity.setRole(
                roles.findById(entity.getRole().getId())
                        .filter(
                                r ->
                                        Boolean.TRUE.equals(r.getActive())
                                                && java.util.Set.of("ADMIN", "MANAGER", "VIEWER")
                                                        .contains(r.getName()))
                        .orElseThrow(TenantErrors::missing));
        return repository.save(entity);
    }

    public void deleteById(Long id) {
        if (tenant.user().getId().equals(id))
            throw TenantErrors.invalid("Cannot delete the current account");
        if (findById(id).isEmpty()) throw TenantErrors.missing();
        repository.deleteById(id);
    }
}
