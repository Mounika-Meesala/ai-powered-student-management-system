
package com.studentmanagement.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.studentmanagement.entity.User;
import com.studentmanagement.repository.UserRepository;

@Configuration
public class AdminInitializer {

    @Value("${app.admin.username:}")
    private String username;

    @Value("${app.admin.email:}")
    private String email;

    @Value("${app.admin.password:}")
    private String password;

    @Bean
    public CommandLineRunner createAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            if (username.isBlank() ||
                email.isBlank() ||
                password.isBlank()) {

                System.out.println(
                    "Admin credentials not configured. Skipping creation."
                );
                return;
            }

            if (userRepository.existsByUsername(username)) {
                System.out.println("Admin account already exists.");
                return;
            }

            if (userRepository.existsByEmail(email)) {
                throw new IllegalStateException(
                    "Admin email already belongs to another account."
                );
            }

            User admin = new User();

            admin.setUsername(username);
            admin.setEmail(email);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setRole("ADMIN");

            userRepository.save(admin);

            System.out.println("Initial Admin account created successfully.");
        };
    }
}
