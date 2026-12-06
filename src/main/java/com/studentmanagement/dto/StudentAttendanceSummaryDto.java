package com.studentmanagement.dto;

import java.util.List;

public record StudentAttendanceSummaryDto(
        Long studentId,
        String studentName,
        String rollNumber,
        String department,
        Integer year,
        long totalClasses,
        long presentCount,
        long lateCount,
        long absentCount,
        double attendancePercentage,
        List<SubjectAttendanceBreakdown> subjectBreakdown,
        List<AttendanceDto> records
) {
    public record SubjectAttendanceBreakdown(
            String subject,
            long totalClasses,
            long presentCount,
            long lateCount,
            long absentCount,
            double percentage
    ) {}
}
