package com.studentmanagement.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GradeRequest(
        @NotNull(message = "Student ID is required")
        Long studentId,

        @NotBlank(message = "Exam name is required")
        @Size(max = 100, message = "Exam name must not exceed 100 characters")
        String examName,

        @NotBlank(message = "Subject is required")
        @Size(max = 100, message = "Subject must not exceed 100 characters")
        String subject,

        @NotBlank(message = "Semester is required")
        @Size(max = 40, message = "Semester must not exceed 40 characters")
        String semester,

        @NotNull(message = "Marks obtained is required")
        @DecimalMin(value = "0.0", message = "Marks obtained cannot be negative")
        Double marksObtained,

        @NotNull(message = "Maximum marks is required")
        @DecimalMin(value = "1.0", message = "Maximum marks must be at least 1")
        Double maxMarks,

        LocalDate examDate,

        @Size(max = 255, message = "Remarks must not exceed 255 characters")
        String remarks
) {}
