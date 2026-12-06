package com.studentmanagement.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studentmanagement.dto.GradeDto;
import com.studentmanagement.dto.GradeRequest;
import com.studentmanagement.dto.StudentGradeSummaryDto;
import com.studentmanagement.dto.StudentGradeSummaryDto.SubjectScoreBreakdown;
import com.studentmanagement.entity.Grade;
import com.studentmanagement.entity.Student;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.GradeRepository;
import com.studentmanagement.repository.StudentRepository;

@Service
public class GradeService {

    private final GradeRepository gradeRepository;
    private final StudentRepository studentRepository;

    public GradeService(
            GradeRepository gradeRepository,
            StudentRepository studentRepository) {
        this.gradeRepository = gradeRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<GradeDto> getGrades(
            Long studentId,
            String department,
            String semester,
            String subject) {

        List<Grade> grades = (studentId != null)
                ? gradeRepository.findByStudentIdOrderByExamDateDescIdDesc(studentId)
                : gradeRepository.findAllByOrderByExamDateDescIdDesc();

        return grades.stream()
                .filter(g -> department == null || department.isBlank()
                        || department.equalsIgnoreCase(g.getStudent().getDepartment()))
                .filter(g -> semester == null || semester.isBlank()
                        || semester.equalsIgnoreCase(g.getSemester()))
                .filter(g -> subject == null || subject.isBlank()
                        || g.getSubject().toLowerCase().contains(subject.trim().toLowerCase()))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public GradeDto createGrade(GradeRequest request) {
        validateMarks(request);
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student not found with id: " + request.studentId()));

        Grade grade = new Grade();
        applyRequest(grade, student, request);
        return toDto(gradeRepository.save(grade));
    }

    @Transactional
    public GradeDto updateGrade(Long id, GradeRequest request) {
        validateMarks(request);
        Grade grade = gradeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grade record not found with id: " + id));
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student not found with id: " + request.studentId()));

        applyRequest(grade, student, request);
        return toDto(gradeRepository.save(grade));
    }

    @Transactional
    public void deleteGrade(Long id) {
        if (!gradeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Grade record not found with id: " + id);
        }
        gradeRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public StudentGradeSummaryDto getStudentGradeSummary(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));
        List<Grade> grades = gradeRepository.findByStudentIdOrderByExamDateDescIdDesc(studentId);

        long totalExams = grades.size();
        long passedExams = grades.stream().filter(g -> !"F".equals(g.getGradeLetter())).count();
        double avgPct = totalExams == 0 ? 0.0 : round2(
                grades.stream().mapToDouble(Grade::getPercentage).average().orElse(0.0));
        double gpa = totalExams == 0 ? 0.0 : round2((avgPct / 100.0) * 4.0);
        String overallGrade = totalExams == 0 ? "N/A" : Grade.computeGradeLetter(avgPct);

        Map<String, List<Grade>> bySubject = grades.stream()
                .collect(Collectors.groupingBy(Grade::getSubject, LinkedHashMap::new, Collectors.toList()));

        List<SubjectScoreBreakdown> breakdown = bySubject.entrySet().stream()
                .map(entry -> {
                    List<Grade> subjectGrades = entry.getValue();
                    double subAvg = round2(subjectGrades.stream()
                            .mapToDouble(Grade::getPercentage)
                            .average()
                            .orElse(0.0));
                    String latestGrade = subjectGrades.get(0).getGradeLetter();
                    return new SubjectScoreBreakdown(
                            entry.getKey(),
                            subjectGrades.size(),
                            subAvg,
                            latestGrade
                    );
                })
                .toList();

        return new StudentGradeSummaryDto(
                student.getId(),
                student.getName(),
                student.getRollNumber(),
                student.getDepartment(),
                student.getYear(),
                totalExams,
                passedExams,
                avgPct,
                gpa,
                overallGrade,
                breakdown,
                grades.stream().map(this::toDto).toList()
        );
    }

    private void validateMarks(GradeRequest request) {
        if (request.marksObtained() > request.maxMarks()) {
            throw new IllegalArgumentException("Marks obtained cannot exceed maximum marks");
        }
    }

    private void applyRequest(Grade grade, Student student, GradeRequest request) {
        grade.setStudent(student);
        grade.setExamName(request.examName().trim());
        grade.setSubject(request.subject().trim());
        grade.setSemester(request.semester().trim());
        grade.setMarksObtained(request.marksObtained());
        grade.setMaxMarks(request.maxMarks());
        grade.setExamDate(request.examDate() != null ? request.examDate() : LocalDate.now());
        grade.setRemarks(request.remarks() != null && !request.remarks().isBlank()
                ? request.remarks().trim()
                : null);
        grade.recomputeDerivedFields();
    }

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private GradeDto toDto(Grade g) {
        Student s = g.getStudent();
        return new GradeDto(
                g.getId(),
                s.getId(),
                s.getName(),
                s.getRollNumber(),
                s.getDepartment(),
                s.getYear(),
                g.getExamName(),
                g.getSubject(),
                g.getSemester(),
                g.getMarksObtained(),
                g.getMaxMarks(),
                g.getPercentage(),
                g.getGradeLetter(),
                g.getExamDate(),
                g.getRemarks(),
                g.getUpdatedAt()
        );
    }
}
