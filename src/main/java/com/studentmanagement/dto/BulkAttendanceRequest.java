package com.studentmanagement.dto;

import java.time.LocalDate;
import java.util.List;

import com.studentmanagement.entity.AttendanceStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BulkAttendanceRequest(
        @NotBlank(message = "Subject is required")
        @Size(max = 100, message = "Subject must not exceed 100 characters")
        String subject,

        @NotNull(message = "Attendance date is required")
        LocalDate attendanceDate,

        @NotEmpty(message = "At least one student attendance entry is required")
        @Valid
        List<StudentEntry> entries
) {
    public record StudentEntry(
            @NotNull(message = "Student ID is required")
            Long studentId,

            @NotNull(message = "Status is required")
            AttendanceStatus status,

            @Size(max = 255, message = "Remarks must not exceed 255 characters")
            String remarks
    ) {}
}
