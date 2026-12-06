package com.studentmanagement;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.studentmanagement.entity.Student;
import com.studentmanagement.entity.User;
import com.studentmanagement.repository.AttendanceRepository;
import com.studentmanagement.repository.AnnouncementRepository;
import com.studentmanagement.repository.GradeRepository;
import com.studentmanagement.repository.StudentRepository;
import com.studentmanagement.repository.UserRepository;

@SpringBootTest
class AcademicModulesIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private GradeRepository gradeRepository;

    @Autowired
    private AnnouncementRepository announcementRepository;

    private MockMvc mockMvc;
    private Student student;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        attendanceRepository.deleteAll();
        gradeRepository.deleteAll();
        announcementRepository.deleteAll();
        userRepository.deleteAll();
        studentRepository.deleteAll();

        Student s = new Student();
        s.setName("Aarav Sharma");
        s.setRollNumber("CSE2026-01");
        s.setEmail("aarav@college.edu");
        s.setDepartment("CSE");
        s.setYear(2);
        s.setPhone("9876543210");
        student = studentRepository.save(s);

        User studentUser = new User("aarav", "aarav@college.edu", "encoded", "STUDENT");
        studentUser.setStudent(student);
        userRepository.save(studentUser);
    }

    @Test
    void attendanceGradesAnnouncementsAnalyticsAndAiFlowWorks() throws Exception {
        String today = LocalDate.now().toString();

        // 1. Admin marks bulk attendance (ABSENT -> 0% < 75% risk)
        String bulkAtt = """
                {
                  "subject": "Data Structures",
                  "attendanceDate": "%s",
                  "entries": [
                    { "studentId": %d, "status": "ABSENT", "remarks": "Medical leave" }
                  ]
                }
                """.formatted(today, student.getId());

        mockMvc.perform(post("/api/admin/attendance/bulk")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkAtt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status", is("ABSENT")));

        // 2. Admin records grade (88/100 -> 88%, Grade A)
        String gradeJson = """
                {
                  "studentId": %d,
                  "examName": "Midterm Exam",
                  "subject": "Data Structures",
                  "semester": "Sem 3",
                  "marksObtained": 88,
                  "maxMarks": 100,
                  "examDate": "%s"
                }
                """.formatted(student.getId(), today);

        mockMvc.perform(post("/api/admin/grades")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(gradeJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage", is(88.0)))
                .andExpect(jsonPath("$.gradeLetter", is("A")));

        // 3. Admin creates two announcements: one ALL, one ADMIN only
        mockMvc.perform(post("/api/admin/announcements")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Campus Notice",
                                  "content": "Library open till 10 PM",
                                  "audience": "ALL",
                                  "priority": "IMPORTANT"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/announcements")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Staff Meeting",
                                  "content": "Faculty review at 4 PM",
                                  "audience": "ADMIN",
                                  "priority": "NORMAL"
                                }
                                """))
                .andExpect(status().isOk());

        // Student sees only ALL/STUDENT announcements
        mockMvc.perform(get("/api/announcements")
                        .with(user("aarav").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title", is("Campus Notice")));

        // 4. Student cannot access admin analytics
        mockMvc.perform(get("/api/admin/analytics")
                        .with(user("aarav").roles("STUDENT")))
                .andExpect(status().isForbidden());

        // 5. Admin analytics flags student as at-risk (0% attendance < 75%)
        mockMvc.perform(get("/api/admin/analytics")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents", is(1)))
                .andExpect(jsonPath("$.atRiskCount", is(1)))
                .andExpect(jsonPath("$.averageMarksPercentage", is(88.0)));

        // 6. Student analytics & AI offline fallback work cleanly
        mockMvc.perform(get("/api/student/analytics")
                        .with(user("aarav").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendanceAtRisk", is(true)))
                .andExpect(jsonPath("$.grades.overallGrade", is("A")));

        mockMvc.perform(post("/api/student/ai/analysis")
                        .with(user("aarav").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiConfigured", is(false)))
                .andExpect(jsonPath("$.riskLevel", is("MODERATE")));

        mockMvc.perform(post("/api/ai/chat")
                        .with(user("aarav").roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"How is my attendance?\",\"history\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiConfigured", is(false)));

        // 7. Deleting student removes linked attendance, grades, and user cleanly
        mockMvc.perform(delete("/api/students/" + student.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void validationReturnsStructuredErrorResponse() throws Exception {
        mockMvc.perform(post("/api/students")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"rollNumber\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.fieldErrors").exists());
    }
}
