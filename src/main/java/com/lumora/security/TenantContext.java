package com.lumora.security;

import static org.springframework.http.HttpStatus.*;

import com.lumora.entity.User;
import com.lumora.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class TenantContext {
    private final UserRepository users;

    public User user() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated())
            throw new ResponseStatusException(UNAUTHORIZED);
        return users.findByEmail(authentication.getName())
                .filter(
                        u ->
                                Boolean.TRUE.equals(u.getActive())
                                        && Boolean.TRUE.equals(u.getRole().getActive()))
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED));
    }

    public Long companyId() {
        return user().getCompany().getId();
    }

    public void requireCompany(Long requested) {
        if (requested == null || !companyId().equals(requested))
            throw new ResponseStatusException(NOT_FOUND, "Company not found");
    }
}
