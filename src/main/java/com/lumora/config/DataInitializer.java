package com.lumora.config;

import com.lumora.entity.Company;
import com.lumora.entity.Department;
import com.lumora.entity.Role;
import com.lumora.entity.User;
import com.lumora.repository.CompanyRepository;
import com.lumora.repository.DepartmentRepository;
import com.lumora.repository.RoleRepository;
import com.lumora.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(
            CompanyRepository companyRepository,
            DepartmentRepository departmentRepository,
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            if (userRepository.findByEmail("admin@lumora.com").isPresent()) {
                return;
            }

            Company company = new Company();
            company.setName("Lumora");
            company.setCreatedAt(LocalDateTime.now());
            company = companyRepository.save(company);

            Department department = new Department();
            department.setName("Administration");
            department.setCreatedAt(LocalDateTime.now());
            department = departmentRepository.save(department);

            Role role = new Role();
            role.setName("ADMIN");
            role.setDescription("System administrator");
            role.setPermissions("ALL");
            role.setActive(true);
            role.setCreatedAt(LocalDateTime.now());
            role = roleRepository.save(role);

            User user = new User();
            user.setFirstName("Lumora");
            user.setLastName("Administrator");
            user.setEmail("admin@lumora.com");
            user.setPasswordHash(passwordEncoder.encode("Admin123!"));
            user.setActive(true);
            user.setCreatedAt(LocalDateTime.now());
            user.setCompany(company);
            user.setDepartment(department);
            user.setRole(role);

            userRepository.save(user);

            System.out.println("========================================");
            System.out.println("LUMORA ADMIN USER CREATED");
            System.out.println("Email: admin@lumora.com");
            System.out.println("Password: Admin123!");
            System.out.println("========================================");
        };
    }
}
