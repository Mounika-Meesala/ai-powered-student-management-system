package com.studentmanagement.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.studentmanagement.dto.GradeDto;
import com.studentmanagement.dto.GradeRequest;
import com.studentmanagement.dto.StudentGradeSummaryDto;
import com.studentmanagement.entity.Student;
import com.studentmanagement.entity.User;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.UserRepository;
import com.studentmanagement.service.GradeService;

import jakarta.validation.Valid;

@RestController
public class GradeController {

    private final GradeService gradeService;
    private final UserRepository userRepository;

    public GradeController(GradeService gradeService, UserRepository userRepository) {
        this.gradeService = gradeService;
        this.userRepository = userRepository;
    }

    @GetMapping("/api/admin/grades")
    public List<GradeDto> getGrades(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String subject) {
        return gradeService.getGrades(studentId, department, semester, subject);
    }

    @PostMapping("/api/admin/grades")
    public GradeDto createGrade(@Valid @RequestBody GradeRequest request) {
        return gradeService.createGrade(request);
    }

    @PutMapping("/api/admin/grades/{id}")
    public GradeDto updateGrade(
            @PathVariable Long id,
            @Valid @RequestBody GradeRequest request) {
        return gradeService.updateGrade(id, request);
    }

    @DeleteMapping("/api/admin/grades/{id}")
    public ResponseEntity<Void> deleteGrade(@PathVariable Long id) {
        gradeService.deleteGrade(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/student/grades")
    public StudentGradeSummaryDto getMyGrades(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Student student = user.getStudent();
        if (student == null) {
            throw new ResourceNotFoundException("Student profile not linked to this account");
        }
        return gradeService.getStudentGradeSummary(student.getId());
    }
}
