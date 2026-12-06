package com.studentmanagement.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.studentmanagement.entity.AttendanceStatus;

public record AttendanceDto(
        Long id,
        Long studentId,
        String studentName,
        String rollNumber,
        String department,
        Integer year,
        String subject,
        LocalDate attendanceDate,
        AttendanceStatus status,
        String remarks,
        String markedBy,
        LocalDateTime updatedAt
) {}
