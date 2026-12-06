package com.studentmanagement.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studentmanagement.dto.AdminAnalyticsDto;
import com.studentmanagement.dto.AdminAnalyticsDto.AtRiskStudent;
import com.studentmanagement.dto.AdminAnalyticsDto.AttendanceTrendPoint;
import com.studentmanagement.dto.StudentAnalyticsDto;
import com.studentmanagement.dto.StudentAttendanceSummaryDto;
import com.studentmanagement.dto.StudentGradeSummaryDto;
import com.studentmanagement.entity.Attendance;
import com.studentmanagement.entity.AttendanceStatus;
import com.studentmanagement.entity.Grade;
import com.studentmanagement.entity.Student;
import com.studentmanagement.repository.AttendanceRepository;
import com.studentmanagement.repository.GradeRepository;
import com.studentmanagement.repository.StudentRepository;

@Service
public class AnalyticsService {

    private static final double ATTENDANCE_RISK_THRESHOLD = 75.0;
    private static final double ACADEMIC_RISK_THRESHOLD = 50.0;

    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final GradeRepository gradeRepository;
    private final AttendanceService attendanceService;
    private final GradeService gradeService;

    public AnalyticsService(
            StudentRepository studentRepository,
            AttendanceRepository attendanceRepository,
            GradeRepository gradeRepository,
            AttendanceService attendanceService,
            GradeService gradeService) {
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.gradeRepository = gradeRepository;
        this.attendanceService = attendanceService;
        this.gradeService = gradeService;
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsDto getAdminAnalytics() {
        List<Student> students = studentRepository.findAll();
        List<Attendance> allAttendance = attendanceRepository.findAllByOrderByAttendanceDateDescIdDesc();
        List<Grade> allGrades = gradeRepository.findAllByOrderByExamDateDescIdDesc();

        Map<String, Long> departmentDistribution = students.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getDepartment() != null ? s.getDepartment() : "Unknown",
                        TreeMap::new,
                        Collectors.counting()));

        Map<Integer, Long> yearDistribution = students.stream()
                .filter(s -> s.getYear() != null)
                .collect(Collectors.groupingBy(
                        Student::getYear,
                        TreeMap::new,
                        Collectors.counting()));

        long totalAttendance = allAttendance.size();
        long attendedTotal = allAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.PRESENT || a.getStatus() == AttendanceStatus.LATE)
                .count();
        double overallAttendanceRate = AttendanceService.calculatePercentage(attendedTotal, totalAttendance);

        long totalExams = allGrades.size();
        double avgMarks = totalExams == 0 ? 0.0 : GradeService.round2(
                allGrades.stream().mapToDouble(Grade::getPercentage).average().orElse(0.0));
        long passedExams = allGrades.stream().filter(g -> !"F".equals(g.getGradeLetter())).count();
        double passRate = AttendanceService.calculatePercentage(passedExams, totalExams);

        Map<String, Double> departmentAttendanceRates = allAttendance.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getStudent().getDepartment(),
                        TreeMap::new,
                        Collectors.collectingAndThen(Collectors.toList(), list -> {
                            long ok = list.stream()
                                    .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                                            || a.getStatus() == AttendanceStatus.LATE)
                                    .count();
                            return AttendanceService.calculatePercentage(ok, list.size());
                        })));

        Map<String, Double> departmentAverageScores = allGrades.stream()
                .collect(Collectors.groupingBy(
                        g -> g.getStudent().getDepartment(),
                        TreeMap::new,
                        Collectors.collectingAndThen(Collectors.toList(), list -> GradeService.round2(
                                list.stream().mapToDouble(Grade::getPercentage).average().orElse(0.0)))));

        Map<String, Long> gradeDistribution = new LinkedHashMap<>();
        for (String letter : List.of("A+", "A", "B+", "B", "C", "D", "F")) {
            gradeDistribution.put(letter, 0L);
        }
        for (Grade g : allGrades) {
            gradeDistribution.computeIfPresent(g.getGradeLetter(), (k, v) -> v + 1);
        }

        Map<LocalDate, List<Attendance>> byDate = allAttendance.stream()
                .collect(Collectors.groupingBy(Attendance::getAttendanceDate, TreeMap::new, Collectors.toList()));
        List<AttendanceTrendPoint> trendPoints = byDate.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .skip(Math.max(0, byDate.size() - 14L))
                .map(entry -> {
                    List<Attendance> list = entry.getValue();
                    long ok = list.stream()
                            .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                                    || a.getStatus() == AttendanceStatus.LATE)
                            .count();
                    return new AttendanceTrendPoint(
                            entry.getKey(),
                            AttendanceService.calculatePercentage(ok, list.size()),
                            list.size());
                })
                .toList();

        Map<Long, List<Attendance>> attByStudent = allAttendance.stream()
                .collect(Collectors.groupingBy(a -> a.getStudent().getId()));
        Map<Long, List<Grade>> gradeByStudent = allGrades.stream()
                .collect(Collectors.groupingBy(g -> g.getStudent().getId()));

        List<AtRiskStudent> atRiskStudents = new ArrayList<>();
        for (Student s : students) {
            List<Attendance> sAtt = attByStudent.getOrDefault(s.getId(), List.of());
            List<Grade> sGrades = gradeByStudent.getOrDefault(s.getId(), List.of());

            Double attPct = sAtt.isEmpty() ? null : AttendanceService.calculatePercentage(
                    sAtt.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                            || a.getStatus() == AttendanceStatus.LATE).count(),
                    sAtt.size());

            Double gradePct = sGrades.isEmpty() ? null : GradeService.round2(
                    sGrades.stream().mapToDouble(Grade::getPercentage).average().orElse(0.0));

            boolean lowAtt = attPct != null && attPct < ATTENDANCE_RISK_THRESHOLD;
            boolean lowGrade = gradePct != null && gradePct < ACADEMIC_RISK_THRESHOLD;

            if (lowAtt || lowGrade) {
                String reason = (lowAtt && lowGrade)
                        ? "Low Attendance & Low Exam Average"
                        : (lowAtt ? "Attendance below 75%" : "Exam average below 50%");
                atRiskStudents.add(new AtRiskStudent(
                        s.getId(),
                        s.getName(),
                        s.getRollNumber(),
                        s.getDepartment(),
                        s.getYear(),
                        attPct,
                        gradePct,
                        reason));
            }
        }

        atRiskStudents.sort(Comparator.comparing(AtRiskStudent::rollNumber, String.CASE_INSENSITIVE_ORDER));

        return new AdminAnalyticsDto(
                students.size(),
                departmentDistribution.size(),
                totalAttendance,
                overallAttendanceRate,
                totalExams,
                avgMarks,
                passRate,
                atRiskStudents.size(),
                departmentDistribution,
                yearDistribution,
                departmentAttendanceRates,
                departmentAverageScores,
                gradeDistribution,
                trendPoints,
                atRiskStudents
        );
    }

    @Transactional(readOnly = true)
    public StudentAnalyticsDto getStudentAnalytics(Long studentId) {
        StudentAttendanceSummaryDto attendance = attendanceService.getStudentSummary(studentId);
        StudentGradeSummaryDto grades = gradeService.getStudentGradeSummary(studentId);

        boolean attendanceAtRisk = attendance.totalClasses() > 0
                && attendance.attendancePercentage() < ATTENDANCE_RISK_THRESHOLD;
        boolean academicAtRisk = grades.totalExams() > 0
                && grades.averagePercentage() < ACADEMIC_RISK_THRESHOLD;

        return new StudentAnalyticsDto(attendance, grades, attendanceAtRisk, academicAtRisk);
    }
}
