
package com.studentmanagement.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studentmanagement.entity.Student;
import com.studentmanagement.entity.User;
import com.studentmanagement.repository.StudentRepository;
import com.studentmanagement.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       StudentRepository studentRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerStudent(String rollNumber,
                                String email,
                                String username,
                                String password) {

        // 1. Check whether the student record exists
        Student student = studentRepository
                .findByRollNumberAndEmailIgnoreCase(
                        rollNumber, email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Invalid roll number or email"));

        // 2. Check whether username is already taken
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException(
                    "Username already exists");
        }

        // 3. Check whether email already has an account
        if (userRepository.existsByEmail(student.getEmail())) {
            throw new RuntimeException(
                    "An account already exists for this email");
        }

        // 4. Check whether this student already has an account
        if (userRepository.findByStudentId(student.getId()).isPresent()) {
            throw new RuntimeException(
                    "An account already exists for this student");
        }

        // 5. Create the student login account
        User user = new User();
        user.setUsername(username);
        user.setEmail(student.getEmail());
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("STUDENT");
        user.setStudent(student);

        return userRepository.save(user);
    }
}
