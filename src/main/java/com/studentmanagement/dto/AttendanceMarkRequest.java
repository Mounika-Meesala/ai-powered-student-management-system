package com.studentmanagement.dto;

import java.time.LocalDate;

import com.studentmanagement.entity.AttendanceStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttendanceMarkRequest(
        @NotNull(message = "Student ID is required")
        Long studentId,

        @NotBlank(message = "Subject is required")
        @Size(max = 100, message = "Subject must not exceed 100 characters")
        String subject,

        @NotNull(message = "Attendance date is required")
        LocalDate attendanceDate,

        @NotNull(message = "Attendance status is required")
        AttendanceStatus status,

        @Size(max = 255, message = "Remarks must not exceed 255 characters")
        String remarks
) {}
