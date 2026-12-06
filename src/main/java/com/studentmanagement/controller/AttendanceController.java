package com.studentmanagement.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.studentmanagement.dto.AttendanceDto;
import com.studentmanagement.dto.AttendanceMarkRequest;
import com.studentmanagement.dto.BulkAttendanceRequest;
import com.studentmanagement.dto.StudentAttendanceSummaryDto;
import com.studentmanagement.entity.Student;
import com.studentmanagement.entity.User;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.UserRepository;
import com.studentmanagement.service.AttendanceService;

import jakarta.validation.Valid;

@RestController
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final UserRepository userRepository;

    public AttendanceController(
            AttendanceService attendanceService,
            UserRepository userRepository) {
        this.attendanceService = attendanceService;
        this.userRepository = userRepository;
    }

    @GetMapping("/api/admin/attendance")
    public List<AttendanceDto> getAttendanceRecords(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) Long studentId) {
        return attendanceService.getAttendanceRecords(date, department, year, subject, studentId);
    }

    @GetMapping("/api/admin/attendance/summary")
    public List<StudentAttendanceSummaryDto> getAllSummaries() {
        return attendanceService.getAllStudentSummaries();
    }

    @PostMapping("/api/admin/attendance")
    public AttendanceDto markAttendance(
            @Valid @RequestBody AttendanceMarkRequest request,
            Authentication authentication) {
        String markedBy = authentication != null ? authentication.getName() : "admin";
        return attendanceService.markAttendance(request, markedBy);
    }

    @PostMapping("/api/admin/attendance/bulk")
    public List<AttendanceDto> markBulkAttendance(
            @Valid @RequestBody BulkAttendanceRequest request,
            Authentication authentication) {
        String markedBy = authentication != null ? authentication.getName() : "admin";
        return attendanceService.markBulkAttendance(request, markedBy);
    }

    @DeleteMapping("/api/admin/attendance/{id}")
    public ResponseEntity<Void> deleteAttendance(@PathVariable Long id) {
        attendanceService.deleteAttendance(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/student/attendance")
    public StudentAttendanceSummaryDto getMyAttendance(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Student student = user.getStudent();
        if (student == null) {
            throw new ResourceNotFoundException("Student profile not linked to this account");
        }
        return attendanceService.getStudentSummary(student.getId());
    }
}
