package com.studentmanagement.dto;

import java.util.List;

public record StudentGradeSummaryDto(
        Long studentId,
        String studentName,
        String rollNumber,
        String department,
        Integer year,
        long totalExams,
        long passedExams,
        double averagePercentage,
        double estimatedGpa,
        String overallGrade,
        List<SubjectScoreBreakdown> subjectBreakdown,
        List<GradeDto> grades
) {
    public record SubjectScoreBreakdown(
            String subject,
            long examCount,
            double averagePercentage,
            String latestGradeLetter
    ) {}
}
