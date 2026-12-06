package com.studentmanagement.controller;

import com.studentmanagement.entity.Student;
import com.studentmanagement.service.StudentService;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    // Get all students
    @GetMapping
    public List<Student> getAllStudents() {
        return service.getAllStudents();
    }

    // Get student by ID
    @GetMapping("/{id}")
    public Student getStudent(@PathVariable Long id) {
        return service.getStudentById(id);
    }

    // Add student
    @PostMapping
    public Student addStudent(@Valid @RequestBody Student student) {
        return service.addStudent(student);
    }

    // Update student
    @PutMapping("/{id}")
    public Student updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody Student student) {

        return service.updateStudent(id, student);
    }

    // Delete student
    @DeleteMapping("/{id}")
    public String deleteStudent(@PathVariable Long id) {
        service.deleteStudent(id);
        return "Student deleted successfully";
    }

    // Search by name
    @GetMapping("/search/name")
    public List<Student> searchByName(
            @RequestParam String name) {

        return service.searchByName(name);
    }

    // Search by roll number
    @GetMapping("/search/roll")
    public List<Student> searchByRollNumber(
            @RequestParam String rollNumber) {

        return service.searchByRollNumber(rollNumber);
    }

    // Filter by department
    @GetMapping("/filter/department")
    public List<Student> filterByDepartment(
            @RequestParam String department) {

        return service.filterByDepartment(department);
    }

    // Filter by year
    @GetMapping("/filter/year")
    public List<Student> filterByYear(
            @RequestParam Integer year) {

        return service.filterByYear(year);
    }
}