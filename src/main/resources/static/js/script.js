const API_URL = "/api/students";

let allStudents = [];
let allGrades = [];
let toastTimer;
let adminChatHistory = [];
const chartInstances = {};

const SECTION_TITLES = {
    dashboard: ["Dashboard", "Overview of students, attendance, grades, and notices"],
    students: ["Students", "Manage student profiles, search, and run AI insights"],
    attendance: ["Attendance Management", "Mark daily subject attendance and review student rates"],
    grades: ["Exams & Grades", "Record exam scores and track semester transcripts"],
    analytics: ["Academic Analytics", "Institutional performance charts and at-risk alerts"],
    announcements: ["Announcements", "Publish and manage campus-wide notices"],
    ai: ["Gemini AI Insights", "AI performance recommendations and administrative chatbot"]
};

// -------------------- Error Helper --------------------
async function extractErrorMessage(response, fallback) {
    const text = await response.text();
    if (!text) return fallback;
    try {
        const json = JSON.parse(text);
        return json.message || json.error || fallback;
    } catch {
        return text;
    }
}

// -------------------- Students --------------------
async function loadStudents() {
    try {
        const response = await fetch(API_URL);
        if (!response.ok) throw new Error("Unable to load students");

        allStudents = await response.json();
        renderStudents(allStudents);
        updateDashboard(allStudents);
        populateStudentSelectors(allStudents);
        updateDepartmentFilter(allStudents);
        renderBulkAttendanceRoster();
    } catch (error) {
        console.error(error);
        showToast("Unable to load students. Check the backend.", true);
    }
}

function renderStudents(students) {
    const table = document.getElementById("student-table");
    const recent = document.getElementById("recent-students");

    if (students.length === 0) {
        table.innerHTML = '<tr><td colspan="8">No students found.</td></tr>';
        recent.innerHTML = '<tr><td colspan="5">No students available.</td></tr>';
    } else {
        table.innerHTML = students.map(student => `
            <tr>
                <td>${student.id}</td>
                <td>${escapeHTML(student.name)}</td>
                <td>${escapeHTML(student.rollNumber)}</td>
                <td>${escapeHTML(student.email)}</td>
                <td>${escapeHTML(student.department)}</td>
                <td>${student.year}</td>
                <td>${escapeHTML(student.phone || "-")}</td>
                <td>
                    <button class="action-btn edit-btn" onclick="editStudent(${student.id})">Edit</button>
                    <button class="action-btn ai-btn" onclick="jumpToStudentAi(${student.id})">AI</button>
                    <button class="action-btn delete-btn" onclick="deleteStudent(${student.id})">Delete</button>
                </td>
            </tr>
        `).join("");

        recent.innerHTML = [...students]
            .sort((a, b) => b.id - a.id)
            .slice(0, 5)
            .map(student => `
                <tr>
                    <td>${student.id}</td>
                    <td>${escapeHTML(student.name)}</td>
                    <td>${escapeHTML(student.rollNumber)}</td>
                    <td>${escapeHTML(student.department)}</td>
                    <td>${student.year}</td>
                </tr>
            `).join("");
    }

    document.getElementById("record-count").textContent =
        `Showing ${students.length} student(s)`;
}

function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[char]);
}

function updateDashboard(students) {
    document.getElementById("total-students").textContent = students.length;
}

function updateDepartmentFilter(students) {
    const departments = [...new Set(students.map(s => s.department).filter(Boolean))].sort();
    ["department-filter", "att-dept-filter", "grade-dept-filter"].forEach(id => {
        const filter = document.getElementById(id);
        if (!filter) return;
        const selected = filter.value;
        filter.innerHTML = '<option value="">All Departments</option>';
        departments.forEach(department => {
            const option = document.createElement("option");
            option.value = department;
            option.textContent = department;
            filter.appendChild(option);
        });
        filter.value = selected;
    });
}

function populateStudentSelectors(students) {
    const sorted = [...students].sort((a, b) =>
        (a.rollNumber || "").localeCompare(b.rollNumber || ""));
    ["grade-student", "ai-student-select"].forEach(id => {
        const select = document.getElementById(id);
        if (!select) return;
        const current = select.value;
        select.innerHTML = '<option value="">Select Student</option>';
        sorted.forEach(s => {
            const opt = document.createElement("option");
            opt.value = s.id;
            opt.textContent = `${s.rollNumber} - ${s.name} (${s.department} Y${s.year})`;
            select.appendChild(opt);
        });
        select.value = current;
    });
}

// Add/Edit Student Modal
function openAddModal() {
    document.getElementById("student-form").reset();
    document.getElementById("student-id").value = "";
    document.getElementById("modal-title").textContent = "Add New Student";
    document.getElementById("save-btn").textContent = "Save Student";
    document.getElementById("student-modal").classList.remove("hidden");
}

function closeModal() {
    document.getElementById("student-modal").classList.add("hidden");
}

document.getElementById("student-form").addEventListener("submit", async function(event) {
    event.preventDefault();

    const id = document.getElementById("student-id").value;
    const student = {
        name: document.getElementById("name").value.trim(),
        rollNumber: document.getElementById("rollNumber").value.trim(),
        email: document.getElementById("email").value.trim(),
        phone: document.getElementById("phone").value.trim(),
        department: document.getElementById("department").value,
        year: Number(document.getElementById("year").value)
    };

    const button = document.getElementById("save-btn");
    button.disabled = true;

    try {
        const response = await fetch(id ? `${API_URL}/${id}` : API_URL, {
            method: id ? "PUT" : "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(student)
        });

        if (!response.ok) {
            throw new Error(await extractErrorMessage(response, "Unable to save student"));
        }

        closeModal();
        showToast(id ? "Student updated successfully!" : "Student added successfully!");
        await loadStudents();
        await loadAnalytics();
    } catch (error) {
        showToast(error.message, true);
    } finally {
        button.disabled = false;
    }
});

function editStudent(id) {
    const student = allStudents.find(s => s.id === id);
    if (!student) return;

    document.getElementById("student-id").value = student.id;
    document.getElementById("name").value = student.name;
    document.getElementById("rollNumber").value = student.rollNumber;
    document.getElementById("email").value = student.email;
    document.getElementById("phone").value = student.phone || "";
    document.getElementById("department").value = student.department;
    document.getElementById("year").value = student.year;

    document.getElementById("modal-title").textContent = "Edit Student";
    document.getElementById("save-btn").textContent = "Update Student";
    document.getElementById("student-modal").classList.remove("hidden");
}

async function deleteStudent(id) {
    if (!confirm("Are you sure you want to delete this student and all linked records?")) {
        return;
    }

    try {
        const response = await fetch(`${API_URL}/${id}`, { method: "DELETE" });
        if (!response.ok) {
            throw new Error(await extractErrorMessage(response, "Unable to delete student"));
        }
        showToast("Student deleted successfully!");
        await loadStudents();
        await loadAnalytics();
    } catch (error) {
        showToast(error.message, true);
    }
}

function applyFilters() {
    const search = document.getElementById("search-input").value.trim().toLowerCase();
    const department = document.getElementById("department-filter").value;
    const year = document.getElementById("year-filter").value;

    const filtered = allStudents.filter(student => {
        const matchesSearch =
            student.name.toLowerCase().includes(search) ||
            student.rollNumber.toLowerCase().includes(search);
        const matchesDepartment = !department || student.department === department;
        const matchesYear = !year || String(student.year) === year;
        return matchesSearch && matchesDepartment && matchesYear;
    });

    renderStudents(filtered);
}

document.getElementById("search-input").addEventListener("input", applyFilters);
document.getElementById("department-filter").addEventListener("change", applyFilters);
document.getElementById("year-filter").addEventListener("change", applyFilters);

function resetFilters() {
    document.getElementById("search-input").value = "";
    document.getElementById("department-filter").value = "";
    document.getElementById("year-filter").value = "";
    renderStudents(allStudents);
}

// -------------------- Attendance --------------------
function initAttendanceDefaults() {
    const dateInput = document.getElementById("att-date");
    if (dateInput && !dateInput.value) {
        dateInput.value = new Date().toISOString().split("T")[0];
    }
}

function renderBulkAttendanceRoster() {
    const tbody = document.getElementById("bulk-attendance-table");
    if (!tbody) return;

    const dept = document.getElementById("att-dept-filter")?.value || "";
    const year = document.getElementById("att-year-filter")?.value || "";

    const filtered = allStudents.filter(s =>
        (!dept || s.department === dept) &&
        (!year || String(s.year) === year)
    );

    if (filtered.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5">No students match the selected class filter.</td></tr>';
        return;
    }

    tbody.innerHTML = filtered.map(s => `
        <tr data-student-id="${s.id}">
            <td>${escapeHTML(s.rollNumber)}</td>
            <td>${escapeHTML(s.name)}</td>
            <td>${escapeHTML(s.department)} - Y${s.year}</td>
            <td>
                <select class="inline-select att-status-select">
                    <option value="PRESENT">Present</option>
                    <option value="ABSENT">Absent</option>
                    <option value="LATE">Late</option>
                </select>
            </td>
            <td>
                <input type="text" class="inline-input att-remarks-input" placeholder="Optional note">
            </td>
        </tr>
    `).join("");
}

function setAllAttendanceStatus(status) {
    document.querySelectorAll(".att-status-select").forEach(select => {
        select.value = status;
    });
}

async function submitBulkAttendance() {
    const date = document.getElementById("att-date").value;
    const subject = document.getElementById("att-subject").value.trim();

    if (!date || !subject) {
        showToast("Please select a date and enter a subject.", true);
        return;
    }

    const rows = document.querySelectorAll("#bulk-attendance-table tr[data-student-id]");
    const entries = Array.from(rows).map(row => ({
        studentId: Number(row.dataset.studentId),
        status: row.querySelector(".att-status-select").value,
        remarks: row.querySelector(".att-remarks-input").value.trim()
    }));

    if (entries.length === 0) {
        showToast("No students in the current roster.", true);
        return;
    }

    try {
        const response = await fetch("/api/admin/attendance/bulk", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ subject, attendanceDate: date, entries })
        });
        if (!response.ok) {
            throw new Error(await extractErrorMessage(response, "Unable to save attendance"));
        }
        showToast(`Saved attendance for ${entries.length} student(s)!`);
        await loadAttendanceData();
        await loadAnalytics();
    } catch (error) {
        showToast(error.message, true);
    }
}

async function loadAttendanceData() {
    try {
        const dateFilter = document.getElementById("att-log-date-filter")?.value || "";
        const logUrl = dateFilter ? `/api/admin/attendance?date=${encodeURIComponent(dateFilter)}` : "/api/admin/attendance";

        const [logsRes, sumRes] = await Promise.all([
            fetch(logUrl),
            fetch("/api/admin/attendance/summary")
        ]);

        if (logsRes.ok) {
            const logs = await logsRes.json();
            const logTable = document.getElementById("attendance-log-table");
            if (logs.length === 0) {
                logTable.innerHTML = '<tr><td colspan="5">No attendance logs found.</td></tr>';
            } else {
                logTable.innerHTML = logs.slice(0, 50).map(a => `
                    <tr>
                        <td>${escapeHTML(a.attendanceDate)}</td>
                        <td>${escapeHTML(a.studentName)} (${escapeHTML(a.rollNumber)})</td>
                        <td>${escapeHTML(a.subject)}</td>
                        <td><span class="badge ${statusBadgeClass(a.status)}">${a.status}</span></td>
                        <td><button class="action-btn delete-btn" onclick="deleteAttendance(${a.id})">Delete</button></td>
                    </tr>
                `).join("");
            }
        }

        if (sumRes.ok) {
            const summaries = await sumRes.json();
            const sumTable = document.getElementById("attendance-summary-table");
            if (summaries.length === 0) {
                sumTable.innerHTML = '<tr><td colspan="4">No students available.</td></tr>';
            } else {
                sumTable.innerHTML = summaries.map(s => {
                    const attended = s.presentCount + s.lateCount;
                    const badgeClass = s.totalClasses === 0
                        ? "badge-info"
                        : (s.attendancePercentage >= 75 ? "badge-success" : "badge-danger");
                    return `
                        <tr>
                            <td>${escapeHTML(s.rollNumber)}</td>
                            <td>${escapeHTML(s.studentName)}</td>
                            <td>${attended} / ${s.totalClasses}</td>
                            <td><span class="badge ${badgeClass}">${s.attendancePercentage}%</span></td>
                        </tr>
                    `;
                }).join("");
            }
        }
    } catch (error) {
        console.error(error);
    }
}

function statusBadgeClass(status) {
    if (status === "PRESENT") return "badge-success";
    if (status === "LATE") return "badge-warning";
    return "badge-danger";
}

async function deleteAttendance(id) {
    try {
        const res = await fetch(`/api/admin/attendance/${id}`, { method: "DELETE" });
        if (!res.ok) throw new Error("Unable to delete attendance record");
        showToast("Attendance record deleted.");
        await loadAttendanceData();
        await loadAnalytics();
    } catch (error) {
        showToast(error.message, true);
    }
}

// -------------------- Grades --------------------
async function loadGrades() {
    try {
        const res = await fetch("/api/admin/grades");
        if (!res.ok) throw new Error("Unable to load grades");

        allGrades = await res.json();
        renderFilteredGrades();
    } catch (error) {
        console.error(error);
    }
}

function resetGradeFilters() {
    document.getElementById("grade-search-filter").value = "";
    document.getElementById("grade-dept-filter").value = "";
    document.getElementById("grade-year-filter").value = "";
    document.getElementById("grade-subject-filter").value = "";
    document.getElementById("grade-semester-filter").value = "";
    renderFilteredGrades();
}

function renderFilteredGrades() {
    const search = (document.getElementById("grade-search-filter")?.value || "").trim().toLowerCase();
    const dept = document.getElementById("grade-dept-filter")?.value || "";
    const year = document.getElementById("grade-year-filter")?.value || "";
    const subject = (document.getElementById("grade-subject-filter")?.value || "").trim().toLowerCase();
    const semester = (document.getElementById("grade-semester-filter")?.value || "").trim().toLowerCase();

    const filtered = allGrades.filter(g => {
        const matchesSearch = !search ||
            (g.studentName || "").toLowerCase().includes(search) ||
            (g.rollNumber || "").toLowerCase().includes(search);
        const matchesDept = !dept || g.department === dept;
        const matchesYear = !year || String(g.year) === year;
        const matchesSubject = !subject || (g.subject || "").toLowerCase().includes(subject);
        const matchesSemester = !semester || (g.semester || "").toLowerCase().includes(semester);
        return matchesSearch && matchesDept && matchesYear && matchesSubject && matchesSemester;
    });

    const summaryEl = document.getElementById("grade-results-summary");
    if (summaryEl) {
        if (filtered.length === 0) {
            summaryEl.textContent = "Showing 0 matching examination record(s)";
        } else {
            const avg = (filtered.reduce((s, g) => s + Number(g.percentage || 0), 0) / filtered.length).toFixed(2);
            const passRate = ((filtered.filter(g => g.gradeLetter !== "F").length / filtered.length) * 100).toFixed(1);
            const high = Math.max(...filtered.map(g => Number(g.percentage || 0)));
            summaryEl.textContent = `Showing ${filtered.length} record(s) • Average: ${avg}% • Pass Rate: ${passRate}% • Highest: ${high}%`;
        }
    }

    const tbody = document.getElementById("grades-table");
    if (filtered.length === 0) {
        tbody.innerHTML = '<tr><td colspan="10">No exam grades match the selected filters.</td></tr>';
        return;
    }

    const grouped = {};
    filtered.forEach(g => {
        const key = g.department || "Unknown";
        if (!grouped[key]) grouped[key] = [];
        grouped[key].push(g);
    });

    tbody.innerHTML = Object.keys(grouped).sort().map(deptName => {
        const rows = grouped[deptName].sort((a, b) => (a.rollNumber || "").localeCompare(b.rollNumber || ""));
        const deptAvg = (rows.reduce((s, r) => s + Number(r.percentage || 0), 0) / rows.length).toFixed(1);
        const headerRow = `
            <tr class="dept-group-row">
                <td colspan="10">${escapeHTML(deptName)} Department — ${rows.length} record(s) • Dept Avg: ${deptAvg}%</td>
            </tr>
        `;
        const itemRows = rows.map(g => `
            <tr>
                <td>${escapeHTML(g.rollNumber)}</td>
                <td>${escapeHTML(g.studentName)}</td>
                <td>${escapeHTML(g.department || "-")} - Y${g.year ?? "-"}</td>
                <td>${escapeHTML(g.examName)}</td>
                <td>${escapeHTML(g.subject)}</td>
                <td>${escapeHTML(g.semester)}</td>
                <td>${g.marksObtained} / ${g.maxMarks}</td>
                <td>${g.percentage}%</td>
                <td><span class="badge ${g.gradeLetter === 'F' ? 'badge-danger' : 'badge-success'}">${escapeHTML(g.gradeLetter)}</span></td>
                <td>
                    <button class="action-btn edit-btn" onclick="editGrade(${g.id})">Edit</button>
                    <button class="action-btn delete-btn" onclick="deleteGrade(${g.id})">Delete</button>
                </td>
            </tr>
        `).join("");
        return headerRow + itemRows;
    }).join("");
}

document.getElementById("grade-form").addEventListener("submit", async function(event) {
    event.preventDefault();
    const id = document.getElementById("grade-id").value;
    const payload = {
        studentId: Number(document.getElementById("grade-student").value),
        examName: document.getElementById("grade-exam").value.trim(),
        subject: document.getElementById("grade-subject").value.trim(),
        semester: document.getElementById("grade-semester").value.trim(),
        marksObtained: Number(document.getElementById("grade-marks").value),
        maxMarks: Number(document.getElementById("grade-max").value),
        examDate: document.getElementById("grade-date").value || null,
        remarks: document.getElementById("grade-remarks").value.trim()
    };

    try {
        const res = await fetch(id ? `/api/admin/grades/${id}` : "/api/admin/grades", {
            method: id ? "PUT" : "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        if (!res.ok) {
            throw new Error(await extractErrorMessage(res, "Unable to save grade"));
        }
        showToast(id ? "Grade updated!" : "Grade recorded!");
        resetGradeForm();
        await loadGrades();
        await loadAnalytics();
    } catch (error) {
        showToast(error.message, true);
    }
});

function editGrade(id) {
    const g = allGrades.find(item => item.id === id);
    if (!g) return;
    document.getElementById("grade-id").value = g.id;
    document.getElementById("grade-student").value = g.studentId;
    document.getElementById("grade-exam").value = g.examName;
    document.getElementById("grade-subject").value = g.subject;
    document.getElementById("grade-semester").value = g.semester;
    document.getElementById("grade-marks").value = g.marksObtained;
    document.getElementById("grade-max").value = g.maxMarks;
    document.getElementById("grade-date").value = g.examDate || "";
    document.getElementById("grade-remarks").value = g.remarks || "";
    document.getElementById("grade-form-title").textContent = "Edit Examination Grade";
    document.getElementById("grade-save-btn").textContent = "Update Grade";
}

function resetGradeForm() {
    document.getElementById("grade-form").reset();
    document.getElementById("grade-id").value = "";
    document.getElementById("grade-max").value = "100";
    document.getElementById("grade-form-title").textContent = "Record Examination Grade";
    document.getElementById("grade-save-btn").textContent = "Save Grade";
}

async function deleteGrade(id) {
    if (!confirm("Delete this grade record?")) return;
    try {
        const res = await fetch(`/api/admin/grades/${id}`, { method: "DELETE" });
        if (!res.ok) throw new Error("Unable to delete grade");
        showToast("Grade deleted.");
        await loadGrades();
        await loadAnalytics();
    } catch (error) {
        showToast(error.message, true);
    }
}

// -------------------- Analytics --------------------
async function loadAnalytics() {
    try {
        const res = await fetch("/api/admin/analytics");
        if (!res.ok) return;
        const data = await res.json();

        document.getElementById("dash-attendance-rate").textContent = `${data.overallAttendanceRate}%`;
        document.getElementById("dash-avg-score").textContent = `${data.averageMarksPercentage}%`;
        document.getElementById("dash-at-risk-note").textContent = `${data.atRiskCount} at-risk student(s)`;

        document.getElementById("an-attendance-rate").textContent = `${data.overallAttendanceRate}%`;
        document.getElementById("an-attendance-count").textContent = `${data.totalAttendanceRecords} records`;
        document.getElementById("an-avg-marks").textContent = `${data.averageMarksPercentage}%`;
        document.getElementById("an-exam-count").textContent = `${data.totalExamRecords} exam entries`;
        document.getElementById("an-pass-rate").textContent = `${data.passRate}%`;
        document.getElementById("an-risk-count").textContent = data.atRiskCount;

        const riskTable = document.getElementById("at-risk-table");
        if (data.atRiskStudents.length === 0) {
            riskTable.innerHTML = '<tr><td colspan="7">No at-risk students flagged.</td></tr>';
        } else {
            riskTable.innerHTML = data.atRiskStudents.map(s => `
                <tr>
                    <td>${escapeHTML(s.rollNumber)}</td>
                    <td>${escapeHTML(s.name)}</td>
                    <td>${escapeHTML(s.department)} - Y${s.year}</td>
                    <td>${s.attendancePercentage !== null ? s.attendancePercentage + "%" : "N/A"}</td>
                    <td>${s.averageMarksPercentage !== null ? s.averageMarksPercentage + "%" : "N/A"}</td>
                    <td><span class="badge badge-danger">${escapeHTML(s.riskReason)}</span></td>
                    <td><button class="action-btn ai-btn" onclick="jumpToStudentAi(${s.studentId})">✦ Analyze</button></td>
                </tr>
            `).join("");
        }

        renderAnalyticsCharts(data);
    } catch (error) {
        console.error(error);
    }
}

function renderAnalyticsCharts(data) {
    if (typeof Chart === "undefined") return;

    const depts = Object.keys(data.departmentDistribution || {});
    const attByDept = depts.map(d => data.departmentAttendanceRates?.[d] ?? 0);
    const avgByDept = depts.map(d => data.departmentAverageScores?.[d] ?? 0);

    renderChart("chart-dept-perf", "bar", {
        labels: depts,
        datasets: [
            { label: "Attendance %", data: attByDept, backgroundColor: "#485175" },
            { label: "Exam Avg %", data: avgByDept, backgroundColor: "#F29F74" }
        ]
    });

    const gradeLabels = Object.keys(data.gradeDistribution || {});
    renderChart("chart-grade-dist", "doughnut", {
        labels: gradeLabels,
        datasets: [{
            data: gradeLabels.map(k => data.gradeDistribution[k]),
            backgroundColor: ["#2D8A4E", "#5BB97B", "#485175", "#7C86AE", "#F29F74", "#F7BD9B", "#C93B3B"]
        }]
    });

    const trend = data.attendanceTrend || [];
    renderChart("chart-att-trend", "line", {
        labels: trend.map(t => t.date),
        datasets: [{
            label: "Daily Attendance %",
            data: trend.map(t => t.attendanceRate),
            borderColor: "#485175",
            backgroundColor: "rgba(242,159,116,0.22)",
            fill: true,
            tension: 0.3
        }]
    });

    const years = Object.keys(data.yearDistribution || {});
    renderChart("chart-year-dist", "bar", {
        labels: years.map(y => `Year ${y}`),
        datasets: [{
            label: "Students",
            data: years.map(y => data.yearDistribution[y]),
            backgroundColor: "#F29F74"
        }]
    });
}

function renderChart(canvasId, type, chartData) {
    const canvas = document.getElementById(canvasId);
    if (!canvas) return;
    if (chartInstances[canvasId]) {
        chartInstances[canvasId].destroy();
    }
    chartInstances[canvasId] = new Chart(canvas, {
        type,
        data: chartData,
        options: {
            responsive: true,
            maintainAspectRatio: false
        }
    });
}

// -------------------- Announcements --------------------
async function loadAnnouncements() {
    try {
        const res = await fetch("/api/announcements");
        if (!res.ok) return;
        const items = await res.json();

        const dashContainer = document.getElementById("dashboard-announcements");
        const adminContainer = document.getElementById("admin-announcements-list");

        if (items.length === 0) {
            const emptyHtml = '<p class="muted-text">No announcements published yet.</p>';
            dashContainer.innerHTML = emptyHtml;
            adminContainer.innerHTML = emptyHtml;
            return;
        }

        dashContainer.innerHTML = items.slice(0, 4).map(a => renderNoticeCard(a, false)).join("");
        adminContainer.innerHTML = items.map(a => renderNoticeCard(a, true)).join("");
    } catch (error) {
        console.error(error);
    }
}

function renderNoticeCard(a, withDelete) {
    const priorityClass = a.priority === "URGENT"
        ? "badge-danger"
        : (a.priority === "IMPORTANT" ? "badge-warning" : "badge-info");
    const dateText = a.createdAt ? a.createdAt.replace("T", " ").slice(0, 16) : "";
    return `
        <div class="notice-item">
            <div class="notice-top">
                <h4>${escapeHTML(a.title)}</h4>
                <div class="inline-actions">
                    <span class="badge ${priorityClass}">${escapeHTML(a.priority)}</span>
                    <span class="badge badge-info">${escapeHTML(a.audience)}</span>
                </div>
            </div>
            <p>${escapeHTML(a.content)}</p>
            <div class="notice-meta">
                <span>Posted by ${escapeHTML(a.createdBy)} • ${escapeHTML(dateText)}</span>
                ${withDelete ? `<button class="action-btn delete-btn" onclick="deleteAnnouncement(${a.id})">Delete</button>` : ""}
            </div>
        </div>
    `;
}

document.getElementById("announcement-form").addEventListener("submit", async function(event) {
    event.preventDefault();
    const payload = {
        title: document.getElementById("ann-title").value.trim(),
        audience: document.getElementById("ann-audience").value,
        priority: document.getElementById("ann-priority").value,
        content: document.getElementById("ann-content").value.trim()
    };

    try {
        const res = await fetch("/api/admin/announcements", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        if (!res.ok) {
            throw new Error(await extractErrorMessage(res, "Unable to publish announcement"));
        }
        document.getElementById("announcement-form").reset();
        showToast("Announcement published!");
        await loadAnnouncements();
    } catch (error) {
        showToast(error.message, true);
    }
});

async function deleteAnnouncement(id) {
    try {
        const res = await fetch(`/api/admin/announcements/${id}`, { method: "DELETE" });
        if (!res.ok) throw new Error("Unable to delete announcement");
        showToast("Announcement deleted.");
        await loadAnnouncements();
    } catch (error) {
        showToast(error.message, true);
    }
}

// -------------------- Gemini AI --------------------
function jumpToStudentAi(studentId) {
    showSection("ai");
    const select = document.getElementById("ai-student-select");
    select.value = String(studentId);
    runAdminStudentAnalysis();
}

function formatAiText(raw) {
    const cleaned = String(raw ?? "")
        .replace(/^#{1,6}\s*/gm, "")
        .replace(/\*\*(.*?)\*\*/g, "$1")
        .replace(/^\s*\*\s+/gm, "• ")
        .replace(/`([^`]*)`/g, "$1")
        .trim();

    return cleaned.split("\n").map(line => {
        const safe = escapeHTML(line);
        if (/^(Summary|Strengths & Gaps|Recommendations|Note):/i.test(line.trim())) {
            const idx = safe.indexOf(":");
            return `<strong>${safe.slice(0, idx + 1)}</strong>${safe.slice(idx + 1)}`;
        }
        return safe;
    }).join("<br>");
}

async function runAdminStudentAnalysis() {
    const studentId = document.getElementById("ai-student-select").value;
    if (!studentId) {
        showToast("Please select a student first.", true);
        return;
    }

    const btn = document.getElementById("ai-analyze-btn");
    const box = document.getElementById("ai-analysis-result");
    btn.disabled = true;
    box.innerHTML = '<p class="muted-text">Generating Gemini AI academic analysis...</p>';

    try {
        const res = await fetch(`/api/admin/ai/analysis/${studentId}`, { method: "POST" });
        if (!res.ok) {
            throw new Error(await extractErrorMessage(res, "Failed to analyze student"));
        }
        const data = await res.json();
        const riskClass = data.riskLevel === "HIGH"
            ? "badge-danger"
            : (data.riskLevel === "MODERATE" ? "badge-warning" : "badge-success");

        box.innerHTML = `
            <div class="ai-metrics-row">
                <span class="badge badge-info">${escapeHTML(data.studentName)} (${escapeHTML(data.rollNumber)})</span>
                <span class="badge ${riskClass}">Risk: ${escapeHTML(data.riskLevel)}</span>
                <span class="badge badge-info">Attendance: ${data.attendancePercentage}%</span>
                <span class="badge badge-info">Avg: ${data.averageMarksPercentage}% (GPA ${data.estimatedGpa})</span>
            </div>
            <div class="ai-markdown">${formatAiText(data.analysis)}</div>
        `;
    } catch (error) {
        box.innerHTML = `<p class="text-danger">${escapeHTML(error.message)}</p>`;
    } finally {
        btn.disabled = false;
    }
}

function sendAdminQuickPrompt(promptText) {
    document.getElementById("admin-chat-input").value = promptText;
    document.getElementById("admin-chat-form").dispatchEvent(new Event("submit"));
}

document.getElementById("admin-chat-form").addEventListener("submit", async function(event) {
    event.preventDefault();
    const input = document.getElementById("admin-chat-input");
    const sendBtn = document.getElementById("admin-chat-send");
    const message = input.value.trim();
    if (!message) return;

    appendAdminChatBubble("user", message);
    input.value = "";
    sendBtn.disabled = true;

    try {
        const res = await fetch("/api/ai/chat", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ message, history: adminChatHistory })
        });
        if (!res.ok) {
            throw new Error(await extractErrorMessage(res, "AI service unavailable"));
        }
        const data = await res.json();
        adminChatHistory.push({ role: "user", text: message });
        adminChatHistory.push({ role: "model", text: data.reply });
        appendAdminChatBubble("bot", data.reply);
    } catch (error) {
        appendAdminChatBubble("bot", "Error: " + error.message);
    } finally {
        sendBtn.disabled = false;
    }
});

function appendAdminChatBubble(type, text) {
    const container = document.getElementById("admin-chat-messages");
    const div = document.createElement("div");
    div.className = `chat-bubble ${type}`;
    if (type === "bot") {
        div.innerHTML = formatAiText(text);
    } else {
        div.textContent = text;
    }
    container.appendChild(div);
    container.scrollTop = container.scrollHeight;
}

// -------------------- Navigation & Toast --------------------
function showSection(section) {
    document.querySelectorAll(".app-section").forEach(sec => {
        sec.classList.toggle("hidden", sec.id !== `${section}-section`);
    });

    const [title, subtitle] = SECTION_TITLES[section] || ["Dashboard", ""];
    document.getElementById("page-title").textContent = title;
    document.getElementById("page-subtitle").textContent = subtitle;

    document.querySelectorAll(".nav-link").forEach(link => {
        link.classList.toggle("active", link.dataset.section === section);
    });

    if (section === "students") applyFilters();
    if (section === "attendance") loadAttendanceData();
    if (section === "grades") loadGrades();
    if (section === "analytics") loadAnalytics();
    if (section === "announcements") loadAnnouncements();
}

document.querySelectorAll(".nav-link").forEach(link => {
    link.addEventListener("click", event => {
        event.preventDefault();
        showSection(link.dataset.section);
    });
});

function showToast(message, isError = false) {
    const toast = document.getElementById("toast");
    toast.textContent = message;
    toast.classList.toggle("error", isError);
    toast.classList.remove("hidden");

    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
        toast.classList.add("hidden");
    }, 3000);
}

// -------------------- Initial Load --------------------
initAttendanceDefaults();
loadStudents();
loadAnalytics();
loadAnnouncements();
loadGrades();
loadAttendanceData();
