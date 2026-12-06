package com.studentmanagement.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studentmanagement.entity.Student;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.AttendanceRepository;
import com.studentmanagement.repository.GradeRepository;
import com.studentmanagement.repository.StudentRepository;
import com.studentmanagement.repository.UserRepository;

@Service
public class StudentService {

    private final StudentRepository repository;
    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final GradeRepository gradeRepository;

    public StudentService(
            StudentRepository repository,
            UserRepository userRepository,
            AttendanceRepository attendanceRepository,
            GradeRepository gradeRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.attendanceRepository = attendanceRepository;
        this.gradeRepository = gradeRepository;
    }

    // View all students
    public List<Student> getAllStudents() {
        return repository.findAll();
    }

    // View student by ID
    public Student getStudentById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException("Student not found"));
    }

    // Add student
    public Student addStudent(Student student) {
        return repository.save(student);
    }

    // Update student
    public Student updateStudent(Long id, Student updatedStudent) {

        Student student = getStudentById(id);

        student.setName(updatedStudent.getName());
        student.setRollNumber(updatedStudent.getRollNumber());
        student.setEmail(updatedStudent.getEmail());
        student.setDepartment(updatedStudent.getDepartment());
        student.setYear(updatedStudent.getYear());
        student.setPhone(updatedStudent.getPhone());

        return repository.save(student);
    }

    // Delete student and linked records cleanly
    @Transactional
    public void deleteStudent(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Student not found");
        }

        attendanceRepository.deleteByStudentId(id);
        gradeRepository.deleteByStudentId(id);
        userRepository.findByStudentId(id).ifPresent(userRepository::delete);
        repository.deleteById(id);
    }

    // Search by name
    public List<Student> searchByName(String name) {
        return repository.findByNameContainingIgnoreCase(name);
    }

    // Search by roll number
    public List<Student> searchByRollNumber(String rollNumber) {
        return repository.findByRollNumberContainingIgnoreCase(
                rollNumber);
    }

    // Filter by department
    public List<Student> filterByDepartment(String department) {
        return repository.findByDepartmentIgnoreCase(department);
    }

    // Filter by year
    public List<Student> filterByYear(Integer year) {
        return repository.findByYear(year);
    }
}
