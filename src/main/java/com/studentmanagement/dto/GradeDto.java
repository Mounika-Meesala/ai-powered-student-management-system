package com.studentmanagement.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record GradeDto(
        Long id,
        Long studentId,
        String studentName,
        String rollNumber,
        String department,
        Integer year,
        String examName,
        String subject,
        String semester,
        Double marksObtained,
        Double maxMarks,
        Double percentage,
        String gradeLetter,
        LocalDate examDate,
        String remarks,
        LocalDateTime updatedAt
) {}
