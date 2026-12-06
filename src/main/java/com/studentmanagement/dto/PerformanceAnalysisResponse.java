package com.studentmanagement.dto;

public record PerformanceAnalysisResponse(
        Long studentId,
        String studentName,
        String rollNumber,
        String department,
        Integer year,
        double attendancePercentage,
        double averageMarksPercentage,
        double estimatedGpa,
        String riskLevel,
        String analysis,
        boolean aiConfigured,
        String model
) {}
