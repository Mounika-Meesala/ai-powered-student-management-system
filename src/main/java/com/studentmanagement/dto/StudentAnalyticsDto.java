package com.studentmanagement.dto;

public record StudentAnalyticsDto(
        StudentAttendanceSummaryDto attendance,
        StudentGradeSummaryDto grades,
        boolean attendanceAtRisk,
        boolean academicAtRisk
) {}
