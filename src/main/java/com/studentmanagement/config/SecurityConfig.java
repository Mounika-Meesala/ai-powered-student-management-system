
package com.studentmanagement.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
    .csrf(csrf -> csrf.disable())
    .authorizeHttpRequests(auth -> auth

                // Public pages & health endpoint
                .requestMatchers(
                    "/", "/login", "/register",
                    "/css/**", "/js/**", "/actuator/health"
                ).permitAll()

                // Admin access
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/students/**").hasRole("ADMIN")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")

                // Student access
                .requestMatchers("/student/**").hasRole("STUDENT")
                .requestMatchers("/api/student/**").hasRole("STUDENT")

                // Shared authenticated endpoints (announcements read, AI chat)
                .requestMatchers("/api/announcements/**").authenticated()
                .requestMatchers("/api/ai/**").authenticated()

                // All other pages require login
                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
    boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

    if (isAdmin) {
        response.sendRedirect("/admin/dashboard");
    } else {
        response.sendRedirect("/student/dashboard");
    }
})
                .permitAll()
            )

            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .permitAll()
            );

        return http.build();
    }
}
