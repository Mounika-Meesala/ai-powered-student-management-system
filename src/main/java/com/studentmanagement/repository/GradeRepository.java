package com.studentmanagement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import com.studentmanagement.entity.Grade;

public interface GradeRepository extends JpaRepository<Grade, Long> {

    @EntityGraph(attributePaths = "student")
    List<Grade> findAllByOrderByExamDateDescIdDesc();

    @EntityGraph(attributePaths = "student")
    List<Grade> findByStudentIdOrderByExamDateDescIdDesc(Long studentId);

    @Modifying
    void deleteByStudentId(Long studentId);
}
