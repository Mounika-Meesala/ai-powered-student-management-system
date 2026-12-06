package com.studentmanagement.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.studentmanagement.dto.AiChatRequest;
import com.studentmanagement.dto.AiChatResponse;
import com.studentmanagement.dto.PerformanceAnalysisResponse;
import com.studentmanagement.entity.Student;
import com.studentmanagement.entity.User;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.UserRepository;
import com.studentmanagement.service.AiInsightsService;

import jakarta.validation.Valid;

@RestController
public class AiController {

    private final AiInsightsService aiInsightsService;
    private final UserRepository userRepository;

    public AiController(
            AiInsightsService aiInsightsService,
            UserRepository userRepository) {
        this.aiInsightsService = aiInsightsService;
        this.userRepository = userRepository;
    }

    @PostMapping("/api/ai/chat")
    public AiChatResponse chat(
            Authentication authentication,
            @Valid @RequestBody AiChatRequest request) {
        return aiInsightsService.chat(authentication, request);
    }

    @PostMapping("/api/student/ai/analysis")
    public PerformanceAnalysisResponse analyzeMyPerformance(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Student student = user.getStudent();
        if (student == null) {
            throw new ResourceNotFoundException("Student profile not linked to this account");
        }
        return aiInsightsService.analyzeStudentPerformance(student.getId());
    }

    @PostMapping("/api/admin/ai/analysis/{studentId}")
    public PerformanceAnalysisResponse analyzeStudentPerformance(@PathVariable Long studentId) {
        return aiInsightsService.analyzeStudentPerformance(studentId);
    }
}
