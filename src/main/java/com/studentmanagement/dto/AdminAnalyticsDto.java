package com.studentmanagement.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record AdminAnalyticsDto(
        long totalStudents,
        long totalDepartments,
        long totalAttendanceRecords,
        double overallAttendanceRate,
        long totalExamRecords,
        double averageMarksPercentage,
        double passRate,
        long atRiskCount,
        Map<String, Long> departmentDistribution,
        Map<Integer, Long> yearDistribution,
        Map<String, Double> departmentAttendanceRates,
        Map<String, Double> departmentAverageScores,
        Map<String, Long> gradeDistribution,
        List<AttendanceTrendPoint> attendanceTrend,
        List<AtRiskStudent> atRiskStudents
) {
    public record AttendanceTrendPoint(
            LocalDate date,
            double attendanceRate,
            long totalMarked
    ) {}

    public record AtRiskStudent(
            Long studentId,
            String name,
            String rollNumber,
            String department,
            Integer year,
            Double attendancePercentage,
            Double averageMarksPercentage,
            String riskReason
    ) {}
}
