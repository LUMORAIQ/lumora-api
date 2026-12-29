package com.lumora.security;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter filter)
            throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(
                        e ->
                                e.authenticationEntryPoint((req, res, ex) -> res.setStatus(401))
                                        .accessDeniedHandler((req, res, ex) -> res.setStatus(403)))
                .authorizeHttpRequests(
                        a ->
                                a.dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR)
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/",
                                                "/index.html",
                                                "/*.js",
                                                "/*.css",
                                                "/media/**",
                                                "/favicon.ico",
                                                "/login",
                                                "/dashboard",
                                                "/reports",
                                                "/lumus",
                                                "/targets",
                                                "/sales",
                                                "/products",
                                                "/inventory",
                                                "/movements",
                                                "/stores",
                                                "/suppliers",
                                                "/companies",
                                                "/departments",
                                                "/roles",
                                                "/users")
                                        .permitAll()
                                        .requestMatchers(
                                                "/api/auth/login",
                                                "/actuator/health",
                                                "/v3/api-docs/**",
                                                "/swagger-ui/**",
                                                "/swagger-ui.html")
                                        .permitAll()
                                        .requestMatchers("/api/lumus/**")
                                        .hasAnyRole("ADMIN", "MANAGER", "VIEWER")
                                        .requestMatchers(HttpMethod.GET, "/api/users/**")
                                        .hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.GET, "/api/**")
                                        .hasAnyRole("ADMIN", "MANAGER", "VIEWER")
                                        .requestMatchers(
                                                "/api/users/**",
                                                "/api/companies/**",
                                                "/api/departments/**",
                                                "/api/roles/**")
                                        .hasRole("ADMIN")
                                        .requestMatchers("/api/**")
                                        .hasAnyRole("ADMIN", "MANAGER")
                                        .anyRequest()
                                        .denyAll())
                .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
