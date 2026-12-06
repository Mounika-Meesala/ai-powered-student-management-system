package com.studentmanagement.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studentmanagement.dto.AdminAnalyticsDto;
import com.studentmanagement.dto.AiChatRequest;
import com.studentmanagement.dto.AiChatResponse;
import com.studentmanagement.dto.AnnouncementDto;
import com.studentmanagement.dto.PerformanceAnalysisResponse;
import com.studentmanagement.dto.StudentAttendanceSummaryDto;
import com.studentmanagement.dto.StudentGradeSummaryDto;
import com.studentmanagement.entity.Student;
import com.studentmanagement.entity.User;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.StudentRepository;
import com.studentmanagement.repository.UserRepository;

@Service
public class AiInsightsService {

    private final GeminiService geminiService;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AttendanceService attendanceService;
    private final GradeService gradeService;
    private final AnalyticsService analyticsService;
    private final AnnouncementService announcementService;

    public AiInsightsService(
            GeminiService geminiService,
            UserRepository userRepository,
            StudentRepository studentRepository,
            AttendanceService attendanceService,
            GradeService gradeService,
            AnalyticsService analyticsService,
            AnnouncementService announcementService) {
        this.geminiService = geminiService;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.attendanceService = attendanceService;
        this.gradeService = gradeService;
        this.analyticsService = analyticsService;
        this.announcementService = announcementService;
    }

    @Transactional(readOnly = true)
    public AiChatResponse chat(Authentication authentication, AiChatRequest request) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        String systemPrompt = isAdmin
                ? buildAdminChatSystemPrompt(authentication.getName())
                : buildStudentChatSystemPrompt(authentication.getName());

        if (!geminiService.isConfigured()) {
            String hint = isAdmin
                    ? "Gemini AI is currently in offline mode because GEMINI_API_KEY is not configured. Set the GEMINI_API_KEY environment variable to enable live AI chat."
                    : "Gemini AI Assistant is not yet activated (GEMINI_API_KEY is not configured). Contact your administrator or set GEMINI_API_KEY to enable live AI chat.";
            return new AiChatResponse(hint, false, geminiService.getModel());
        }

        String reply = geminiService.generateContent(systemPrompt, request.history(), request.message().trim());
        return new AiChatResponse(reply, true, geminiService.getModel());
    }

    @Transactional(readOnly = true)
    public PerformanceAnalysisResponse analyzeStudentPerformance(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));

        StudentAttendanceSummaryDto attendance = attendanceService.getStudentSummary(studentId);
        StudentGradeSummaryDto grades = gradeService.getStudentGradeSummary(studentId);
        String riskLevel = determineRiskLevel(attendance, grades);

        if (!geminiService.isConfigured()) {
            String fallback = buildDeterministicAnalysis(student, attendance, grades, riskLevel);
            return new PerformanceAnalysisResponse(
                    student.getId(),
                    student.getName(),
                    student.getRollNumber(),
                    student.getDepartment(),
                    student.getYear(),
                    attendance.attendancePercentage(),
                    grades.averagePercentage(),
                    grades.estimatedGpa(),
                    riskLevel,
                    fallback,
                    false,
                    geminiService.getModel()
            );
        }

        String systemPrompt = """
                You are an academic advisor inside a Student Management System.
                Analyze ONLY the student's recorded attendance and exam data. Do not invent courses, projects, careers, or generic filler.
                Rules:
                - Write plain text only. NEVER use Markdown symbols like #, ##, ###, **, __, or *.
                - Keep the entire response under 110 words.
                - Use exactly these 3 short sections with plain labels:
                  Summary: 1-2 short sentences on overall standing, attendance, and exam performance.
                  Strengths & Gaps: 2-3 brief bullet lines starting with "- " citing actual subjects/numbers.
                  Recommendations: 2 concise, practical action items starting with "- ".
                """;

        String userPrompt = buildPerformancePrompt(student, attendance, grades, riskLevel);
        String aiText = geminiService.generateContent(systemPrompt, List.of(), userPrompt);

        return new PerformanceAnalysisResponse(
                student.getId(),
                student.getName(),
                student.getRollNumber(),
                student.getDepartment(),
                student.getYear(),
                attendance.attendancePercentage(),
                grades.averagePercentage(),
                grades.estimatedGpa(),
                riskLevel,
                aiText,
                true,
                geminiService.getModel()
        );
    }

    private String buildAdminChatSystemPrompt(String username) {
        AdminAnalyticsDto analytics = analyticsService.getAdminAnalytics();
        List<AnnouncementDto> recentNotices = announcementService.getAnnouncementsForRole(true)
                .stream().limit(5).toList();

        String noticesText = recentNotices.isEmpty() ? "None" : recentNotices.stream()
                .map(n -> "- [" + n.priority() + "] " + n.title() + ": " + n.content())
                .collect(Collectors.joining("\n"));

        String atRiskText = analytics.atRiskStudents().isEmpty() ? "None" : analytics.atRiskStudents().stream()
                .limit(10)
                .map(s -> String.format("- %s (%s, %s Y%d): Att=%.1f%%, Avg=%.1f%% (%s)",
                        s.name(), s.rollNumber(), s.department(), s.year(),
                        s.attendancePercentage() != null ? s.attendancePercentage() : 0.0,
                        s.averageMarksPercentage() != null ? s.averageMarksPercentage() : 0.0,
                        s.riskReason()))
                .collect(Collectors.joining("\n"));

        return """
                You are StudentHub AI, an administrative academic assistant helping admin user '%s'.
                Use ONLY the institutional data below when citing numbers.
                Be concise and direct. Reply in clean plain text without Markdown headings (#, ###) or asterisks (**).

                Institutional Snapshot:
                - Total Students: %d across %d departments
                - Overall Attendance Rate: %.2f%% (%d records)
                - Average Exam Score: %.2f%% (%d exam records, Pass Rate: %.2f%%)
                - Department Counts: %s
                - Department Attendance Rates: %s
                - Department Average Scores: %s
                - At-Risk Students (%d):
                %s

                Recent Announcements:
                %s
                """.formatted(
                username,
                analytics.totalStudents(),
                analytics.totalDepartments(),
                analytics.overallAttendanceRate(),
                analytics.totalAttendanceRecords(),
                analytics.averageMarksPercentage(),
                analytics.totalExamRecords(),
                analytics.passRate(),
                analytics.departmentDistribution(),
                analytics.departmentAttendanceRates(),
                analytics.departmentAverageScores(),
                analytics.atRiskCount(),
                atRiskText,
                noticesText
        );
    }

    private String buildStudentChatSystemPrompt(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Student student = user.getStudent();
        if (student == null) {
            return "You are StudentHub AI, a helpful academic assistant for students.";
        }

        StudentAttendanceSummaryDto attendance = attendanceService.getStudentSummary(student.getId());
        StudentGradeSummaryDto grades = gradeService.getStudentGradeSummary(student.getId());
        List<AnnouncementDto> notices = announcementService.getAnnouncementsForRole(false)
                .stream().limit(5).toList();

        String subjectAtt = attendance.subjectBreakdown().isEmpty() ? "No attendance recorded yet"
                : attendance.subjectBreakdown().stream()
                        .map(b -> String.format("- %s: %.1f%% (%d/%d attended)",
                                b.subject(), b.percentage(), b.presentCount() + b.lateCount(), b.totalClasses()))
                        .collect(Collectors.joining("\n"));

        String subjectGrades = grades.subjectBreakdown().isEmpty() ? "No exam grades recorded yet"
                : grades.subjectBreakdown().stream()
                        .map(b -> String.format("- %s: %.1f%% (Latest: %s across %d exams)",
                                b.subject(), b.averagePercentage(), b.latestGradeLetter(), b.examCount()))
                        .collect(Collectors.joining("\n"));

        String noticeList = notices.isEmpty() ? "None"
                : notices.stream()
                        .map(n -> "- [" + n.priority() + "] " + n.title() + ": " + n.content())
                        .collect(Collectors.joining("\n"));

        return """
                You are StudentHub AI, a supportive academic mentor chatbot for student %s (Roll: %s, Dept: %s, Year: %d).
                Use ONLY the student's actual records below when referencing their performance, and help with study strategies, attendance recovery, and academic questions.
                Be concise and direct. Reply in clean plain text without Markdown headings (#, ###) or asterisks (**).

                Attendance Summary:
                - Overall: %.2f%% (%d present, %d late, %d absent out of %d classes)
                %s

                Exam & Grade Summary:
                - Average: %.2f%% | Estimated GPA: %.2f/4.0 | Overall Grade: %s | Passed: %d/%d
                %s

                Recent Campus Announcements:
                %s
                """.formatted(
                student.getName(),
                student.getRollNumber(),
                student.getDepartment(),
                student.getYear(),
                attendance.attendancePercentage(),
                attendance.presentCount(),
                attendance.lateCount(),
                attendance.absentCount(),
                attendance.totalClasses(),
                subjectAtt,
                grades.averagePercentage(),
                grades.estimatedGpa(),
                grades.overallGrade(),
                grades.passedExams(),
                grades.totalExams(),
                subjectGrades,
                noticeList
        );
    }

    private String buildPerformancePrompt(
            Student student,
            StudentAttendanceSummaryDto attendance,
            StudentGradeSummaryDto grades,
            String riskLevel) {

        String attDetails = attendance.subjectBreakdown().isEmpty() ? "No attendance records yet."
                : attendance.subjectBreakdown().stream()
                        .map(b -> String.format("- %s: %.2f%% (%d present, %d late, %d absent / %d total)",
                                b.subject(), b.percentage(), b.presentCount(), b.lateCount(), b.absentCount(), b.totalClasses()))
                        .collect(Collectors.joining("\n"));

        String gradeDetails = grades.grades().isEmpty() ? "No exam grades recorded yet."
                : grades.grades().stream()
                        .limit(20)
                        .map(g -> String.format("- %s | %s (%s): %.1f/%.1f (%.2f%%, Grade %s)",
                                g.subject(), g.examName(), g.semester(),
                                g.marksObtained(), g.maxMarks(), g.percentage(), g.gradeLetter()))
                        .collect(Collectors.joining("\n"));

        return """
                Student: %s (Roll Number: %s, Department: %s, Year: %d)
                Computed Risk Level: %s

                Overall Attendance: %.2f%% (%d total classes: %d present, %d late, %d absent)
                Subject-wise Attendance:
                %s

                Overall Exam Average: %.2f%% | Estimated GPA: %.2f/4.0 | Overall Grade: %s | Passed: %d/%d
                Recent Exam Results:
                %s
                """.formatted(
                student.getName(),
                student.getRollNumber(),
                student.getDepartment(),
                student.getYear(),
                riskLevel,
                attendance.attendancePercentage(),
                attendance.totalClasses(),
                attendance.presentCount(),
                attendance.lateCount(),
                attendance.absentCount(),
                attDetails,
                grades.averagePercentage(),
                grades.estimatedGpa(),
                grades.overallGrade(),
                grades.passedExams(),
                grades.totalExams(),
                gradeDetails
        );
    }

    private String determineRiskLevel(
            StudentAttendanceSummaryDto attendance,
            StudentGradeSummaryDto grades) {
        boolean lowAtt = attendance.totalClasses() > 0 && attendance.attendancePercentage() < 75.0;
        boolean lowGrade = grades.totalExams() > 0 && grades.averagePercentage() < 50.0;
        boolean borderlineAtt = attendance.totalClasses() > 0 && attendance.attendancePercentage() < 82.0;
        boolean borderlineGrade = grades.totalExams() > 0 && grades.averagePercentage() < 65.0;

        if (lowAtt && lowGrade) {
            return "HIGH";
        }
        if (lowAtt || lowGrade || (borderlineAtt && borderlineGrade)) {
            return "MODERATE";
        }
        return "LOW";
    }

    private String buildDeterministicAnalysis(
            Student student,
            StudentAttendanceSummaryDto attendance,
            StudentGradeSummaryDto grades,
            String riskLevel) {
        StringBuilder sb = new StringBuilder();
        sb.append("Note: Gemini AI is offline (GEMINI_API_KEY not configured). Showing rule-based summary.\n\n");
        sb.append("Summary:\n");
        sb.append(String.format("%s (%s, %s Year %d) has %s risk, %.2f%% attendance (%d/%d attended), and %.2f%% exam average (GPA %.2f, Grade %s).\n\n",
                student.getName(), student.getRollNumber(), student.getDepartment(), student.getYear(),
                riskLevel,
                attendance.attendancePercentage(),
                attendance.presentCount() + attendance.lateCount(),
                attendance.totalClasses(),
                grades.averagePercentage(), grades.estimatedGpa(), grades.overallGrade()));

        sb.append("Recommendations:\n");
        if (attendance.totalClasses() > 0 && attendance.attendancePercentage() < 75.0) {
            sb.append("- Attendance is below 75%. Prioritize attending upcoming classes.\n");
        } else {
            sb.append("- Maintain attendance above the 75% requirement.\n");
        }
        if (grades.totalExams() > 0 && grades.averagePercentage() < 60.0) {
            sb.append("- Focus revision on lower-scoring subjects and attend faculty office hours.\n");
        } else if (grades.totalExams() == 0) {
            sb.append("- No exam results recorded yet; add exam scores to track subject performance.\n");
        } else {
            sb.append("- Keep up consistent study habits across upcoming assessments.\n");
        }
        return sb.toString();
    }
}
