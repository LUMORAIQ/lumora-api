package com.lumora.controller;

import com.lumora.dto.*;
import com.lumora.entity.*;
import com.lumora.security.TenantContext;
import com.lumora.service.*;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final TenantContext tenant;
    private final PasswordEncoder encoder;

    @GetMapping
    public List<UserResponseDTO> findAll() {
        return userService.findAll().stream().map(this::dto).toList();
    }

    @GetMapping("/{id}")
    public UserResponseDTO findById(@PathVariable Long id) {
        return dto(userService.findById(id).orElseThrow(TenantErrors::missing));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDTO create(@Valid @RequestBody UserRequestDTO request) {
        User user = new User();
        user.setCreatedAt(LocalDateTime.now());
        return dto(save(user, request));
    }

    @PutMapping("/{id}")
    public UserResponseDTO update(
            @PathVariable Long id, @Valid @RequestBody UserRequestDTO request) {
        return dto(save(userService.findById(id).orElseThrow(TenantErrors::missing), request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        userService.deleteById(id);
    }

    private User save(User u, UserRequestDTO r) {
        if (u.getId() != null
                && u.getId().equals(tenant.user().getId())
                && (!r.getActive()
                        || !u.getRole().getId().equals(r.getRoleId())
                        || !u.getEmail().equalsIgnoreCase(r.getEmail())))
            throw TenantErrors.invalid("Cannot change your own account access or email");
        u.setFirstName(r.getFirstName());
        u.setLastName(r.getLastName());
        u.setEmail(r.getEmail().strip().toLowerCase(java.util.Locale.ROOT));
        u.setActive(r.getActive());
        if (r.getPassword() != null && !r.getPassword().isBlank()) {
            if (r.getPassword().length() < 10
                    || r.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                            > 72)
                throw TenantErrors.invalid(
                        "Password must have at least 10 characters and at most 72 UTF-8 bytes");
            u.setPasswordHash(encoder.encode(r.getPassword()));
        } else if (u.getId() == null) throw TenantErrors.invalid("Password required");
        Company c = new Company();
        c.setId(r.getCompanyId());
        u.setCompany(c);
        Department d = new Department();
        d.setId(r.getDepartmentId());
        u.setDepartment(d);
        Role role = new Role();
        role.setId(r.getRoleId());
        u.setRole(role);
        return userService.save(u);
    }

    private UserResponseDTO dto(User u) {
        UserResponseDTO r = new UserResponseDTO();
        r.setId(u.getId());
        r.setFirstName(u.getFirstName());
        r.setLastName(u.getLastName());
        r.setEmail(u.getEmail());
        r.setActive(u.getActive());
        r.setCreatedAt(u.getCreatedAt());
        r.setCompanyId(u.getCompany().getId());
        r.setDepartmentId(u.getDepartment().getId());
        r.setRoleId(u.getRole().getId());
        return r;
    }
}
