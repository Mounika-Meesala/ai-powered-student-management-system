package com.studentmanagement.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.studentmanagement.dto.AdminAnalyticsDto;
import com.studentmanagement.dto.StudentAnalyticsDto;
import com.studentmanagement.entity.Student;
import com.studentmanagement.entity.User;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.UserRepository;
import com.studentmanagement.service.AnalyticsService;

@RestController
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final UserRepository userRepository;

    public AnalyticsController(
            AnalyticsService analyticsService,
            UserRepository userRepository) {
        this.analyticsService = analyticsService;
        this.userRepository = userRepository;
    }

    @GetMapping("/api/admin/analytics")
    public AdminAnalyticsDto getAdminAnalytics() {
        return analyticsService.getAdminAnalytics();
    }

    @GetMapping("/api/student/analytics")
    public StudentAnalyticsDto getStudentAnalytics(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Student student = user.getStudent();
        if (student == null) {
            throw new ResourceNotFoundException("Student profile not linked to this account");
        }
        return analyticsService.getStudentAnalytics(student.getId());
    }
}
