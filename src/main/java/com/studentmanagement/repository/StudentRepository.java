
package com.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studentmanagement.entity.Student;

public interface StudentRepository
        extends JpaRepository<Student, Long> {

    List<Student> findByNameContainingIgnoreCase(String name);

    List<Student> findByRollNumberContainingIgnoreCase(String rollNumber);

    List<Student> findByDepartmentIgnoreCase(String department);

    List<Student> findByYear(Integer year);

    // Find a student using their exact roll number
    Optional<Student> findByRollNumber(String rollNumber);

    // Verify whether a student exists with this roll number and email
    Optional<Student> findByRollNumberAndEmailIgnoreCase(
            String rollNumber, String email);
}
