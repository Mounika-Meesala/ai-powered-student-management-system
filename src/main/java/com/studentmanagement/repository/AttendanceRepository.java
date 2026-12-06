package com.studentmanagement.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import com.studentmanagement.entity.Attendance;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    @EntityGraph(attributePaths = "student")
    List<Attendance> findAllByOrderByAttendanceDateDescIdDesc();

    @EntityGraph(attributePaths = "student")
    List<Attendance> findByStudentIdOrderByAttendanceDateDescIdDesc(Long studentId);

    @EntityGraph(attributePaths = "student")
    List<Attendance> findByAttendanceDateOrderByStudentRollNumberAsc(LocalDate attendanceDate);

    Optional<Attendance> findByStudentIdAndSubjectIgnoreCaseAndAttendanceDate(
            Long studentId, String subject, LocalDate attendanceDate);

    @Modifying
    void deleteByStudentId(Long studentId);
}
