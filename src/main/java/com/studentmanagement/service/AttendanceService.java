package com.studentmanagement.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studentmanagement.dto.AttendanceDto;
import com.studentmanagement.dto.AttendanceMarkRequest;
import com.studentmanagement.dto.BulkAttendanceRequest;
import com.studentmanagement.dto.StudentAttendanceSummaryDto;
import com.studentmanagement.dto.StudentAttendanceSummaryDto.SubjectAttendanceBreakdown;
import com.studentmanagement.entity.Attendance;
import com.studentmanagement.entity.AttendanceStatus;
import com.studentmanagement.entity.Student;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.AttendanceRepository;
import com.studentmanagement.repository.StudentRepository;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentRepository studentRepository) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto> getAttendanceRecords(
            LocalDate date,
            String department,
            Integer year,
            String subject,
            Long studentId) {

        List<Attendance> records = (studentId != null)
                ? attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(studentId)
                : attendanceRepository.findAllByOrderByAttendanceDateDescIdDesc();

        return records.stream()
                .filter(a -> date == null || date.equals(a.getAttendanceDate()))
                .filter(a -> department == null || department.isBlank()
                        || department.equalsIgnoreCase(a.getStudent().getDepartment()))
                .filter(a -> year == null || year.equals(a.getStudent().getYear()))
                .filter(a -> subject == null || subject.isBlank()
                        || a.getSubject().toLowerCase().contains(subject.trim().toLowerCase()))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AttendanceDto markAttendance(AttendanceMarkRequest request, String markedBy) {
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student not found with id: " + request.studentId()));

        String normalizedSubject = request.subject().trim();
        Attendance attendance = upsertAttendance(
                student,
                normalizedSubject,
                request.attendanceDate(),
                request.status(),
                request.remarks(),
                markedBy
        );

        return toDto(attendanceRepository.save(attendance));
    }

    @Transactional
    public List<AttendanceDto> markBulkAttendance(BulkAttendanceRequest request, String markedBy) {
        String normalizedSubject = request.subject().trim();
        List<Attendance> toSave = new ArrayList<>();

        for (BulkAttendanceRequest.StudentEntry entry : request.entries()) {
            Student student = studentRepository.findById(entry.studentId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Student not found with id: " + entry.studentId()));

            toSave.add(upsertAttendance(
                    student,
                    normalizedSubject,
                    request.attendanceDate(),
                    entry.status(),
                    entry.remarks(),
                    markedBy
            ));
        }

        return attendanceRepository.saveAll(toSave).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public void deleteAttendance(Long id) {
        if (!attendanceRepository.existsById(id)) {
            throw new ResourceNotFoundException("Attendance record not found with id: " + id);
        }
        attendanceRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<StudentAttendanceSummaryDto> getAllStudentSummaries() {
        List<Student> students = studentRepository.findAll();
        Map<Long, List<Attendance>> byStudent = attendanceRepository
                .findAllByOrderByAttendanceDateDescIdDesc()
                .stream()
                .collect(Collectors.groupingBy(a -> a.getStudent().getId()));

        return students.stream()
                .sorted(Comparator.comparing(Student::getRollNumber, String.CASE_INSENSITIVE_ORDER))
                .map(student -> buildSummary(student, byStudent.getOrDefault(student.getId(), List.of()), false))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentAttendanceSummaryDto getStudentSummary(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));
        List<Attendance> records = attendanceRepository.findByStudentIdOrderByAttendanceDateDescIdDesc(studentId);
        return buildSummary(student, records, true);
    }

    private Attendance upsertAttendance(
            Student student,
            String subject,
            LocalDate date,
            AttendanceStatus status,
            String remarks,
            String markedBy) {
        Attendance attendance = attendanceRepository
                .findByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(student.getId(), subject, date)
                .orElseGet(Attendance::new);

        attendance.setStudent(student);
        attendance.setSubject(subject);
        attendance.setAttendanceDate(date);
        attendance.setStatus(status);
        attendance.setRemarks(remarks != null && !remarks.isBlank() ? remarks.trim() : null);
        attendance.setMarkedBy(markedBy);
        return attendance;
    }

    private StudentAttendanceSummaryDto buildSummary(
            Student student,
            List<Attendance> records,
            boolean includeRecords) {
        long total = records.size();
        long present = records.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(a -> a.getStatus() == AttendanceStatus.LATE).count();
        long absent = records.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
        double percentage = calculatePercentage(present + late, total);

        Map<String, List<Attendance>> bySubject = records.stream()
                .collect(Collectors.groupingBy(Attendance::getSubject, LinkedHashMap::new, Collectors.toList()));

        List<SubjectAttendanceBreakdown> breakdown = bySubject.entrySet().stream()
                .map(entry -> {
                    List<Attendance> list = entry.getValue();
                    long subTotal = list.size();
                    long subPresent = list.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
                    long subLate = list.stream().filter(a -> a.getStatus() == AttendanceStatus.LATE).count();
                    long subAbsent = list.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
                    return new SubjectAttendanceBreakdown(
                            entry.getKey(),
                            subTotal,
                            subPresent,
                            subLate,
                            subAbsent,
                            calculatePercentage(subPresent + subLate, subTotal)
                    );
                })
                .toList();

        List<AttendanceDto> recordDtos = includeRecords
                ? records.stream().map(this::toDto).toList()
                : List.of();

        return new StudentAttendanceSummaryDto(
                student.getId(),
                student.getName(),
                student.getRollNumber(),
                student.getDepartment(),
                student.getYear(),
                total,
                present,
                late,
                absent,
                percentage,
                breakdown,
                recordDtos
        );
    }

    public static double calculatePercentage(long attended, long total) {
        if (total == 0) {
            return 0.0;
        }
        return Math.round(((double) attended / total) * 10000.0) / 100.0;
    }

    private AttendanceDto toDto(Attendance a) {
        Student s = a.getStudent();
        return new AttendanceDto(
                a.getId(),
                s.getId(),
                s.getName(),
                s.getRollNumber(),
                s.getDepartment(),
                s.getYear(),
                a.getSubject(),
                a.getAttendanceDate(),
                a.getStatus(),
                a.getRemarks(),
                a.getMarkedBy(),
                a.getUpdatedAt()
        );
    }
}
