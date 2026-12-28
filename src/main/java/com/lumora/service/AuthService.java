package com.lumora.service;

import com.lumora.dto.LoginRequestDTO;
import com.lumora.dto.LoginResponseDTO;
import com.lumora.entity.User;
import com.lumora.repository.UserRepository;
import com.lumora.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponseDTO login(LoginRequestDTO request) {

        User user =
                userRepository
                        .findByEmail(request.getEmail().strip().toLowerCase(java.util.Locale.ROOT))
                        .orElseThrow(
                                () ->
                                        new org.springframework.web.server.ResponseStatusException(
                                                org.springframework.http.HttpStatus.UNAUTHORIZED,
                                                "Invalid email or password"));

        if (!Boolean.TRUE.equals(user.getActive())
                || !Boolean.TRUE.equals(user.getRole().getActive())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        String token = jwtService.generateToken(user.getEmail());

        return new LoginResponseDTO(
                token,
                user.getEmail(),
                user.getRole().getName(),
                user.getCompany().getId(),
                user.getFirstName(),
                user.getLastName());
    }
}
