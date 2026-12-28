package com.lumora.repository;

import com.lumora.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    java.util.List<User> findAllByCompany_Id(Long companyId);

    java.util.Optional<User> findByIdAndCompany_Id(Long id, Long companyId);
}
