package com.tzz.student;

import com.tzz.student.dao.CsvFileStudentRepository;
import com.tzz.student.dao.InMemoryStudentRepository;
import com.tzz.student.model.Student;
import com.tzz.student.service.StudentService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Zero-dependency unit, security, and performance test suite for StudentManager.
 * Run via: make test
 */
public class StudentManagerTest {
    private static int passed = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("FAIL: " + msg);
        }
        passed++;
    }

    private static void expectThrows(Class<? extends Throwable> expected, ThrowingRunnable fn, String msg) {
        try {
            fn.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                passed++;
                return;
            }
            throw new AssertionError("FAIL (" + msg + "): expected " + expected.getSimpleName() + ", got " + t);
        }
        throw new AssertionError("FAIL (" + msg + "): expected exception " + expected.getSimpleName());
    }

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Throwable;
    }

    public static void main(String[] args) throws Exception {
        // 1. CRUD lifecycle & duplicate guard
        InMemoryStudentRepository repo = new InMemoryStudentRepository();
        StudentService svc = new StudentService(repo);

        svc.createStudent(new Student("S202601", "Alice", "女", 20, "计算机学院", "东校区 1 栋"));
        svc.createStudent(new Student("S202602", "Bob", "男", 23, "软件学院", "西校区 2 栋"));
        svc.createStudent(new Student("S202603", "Charlie", "男", 19, "计算机学院", "南校区 3 栋"));
        check(svc.listAll().size() == 3, "insert 3 students");

        expectThrows(SQLException.class,
                () -> svc.createStudent(new Student("S202601", "Dup", "女", 20, "计算机学院", "x")),
                "duplicate student id rejected");

        // 2. Update & findById
        svc.updateStudent(new Student("S202602", "Bob Updated", "男", 24, "软件学院", "新地址"));
        check(svc.findById("S202602").orElseThrow().getAge() == 24, "update persisted");

        // 3. Filter & search
        check(svc.findOlderThan(20).size() == 1, "findOlderThan(20) returns 1");
        check(svc.search("计算机").size() == 2, "search by department");
        check(svc.search("alice").size() == 1, "case-insensitive search");

        // 4. Department analytics
        Map<String, Integer> stats = svc.countByDepartment();
        check(stats.get("计算机学院") == 2 && stats.get("软件学院") == 1, "department counts");

        // 5. Strict domain validation
        expectThrows(IllegalArgumentException.class,
                () -> svc.createStudent(new Student("bad id!", "A", "男", 20, "CS", "")),
                "invalid ID rejected");
        expectThrows(IllegalArgumentException.class,
                () -> svc.createStudent(new Student("S999", "A", "男", 3, "CS", "")),
                "age < 5 rejected");
        expectThrows(IllegalArgumentException.class,
                () -> svc.createStudent(new Student("S999", "A", "未知", 20, "CS", "")),
                "invalid sex rejected");

        // 6. Formula-injection-safe CSV export
        svc.createStudent(new Student("S202604", "=CMD|' /C calc'!A0", "男", 21, "安全学院", "addr, with \"quotes\""));
        String csv = svc.exportCsv();
        check(csv.contains("'=CMD|' /C calc'!A0"), "CSV neutralizes leading '=' formula injection");
        check(csv.contains("\"addr, with \"\"quotes\"\"\""), "CSV RFC-4180 quotes & escapes commas/quotes");

        // 7. Delete & missing delete error
        svc.deleteStudent("S202604");
        check(svc.listAll().size() == 3, "delete decrements count");
        expectThrows(SQLException.class, () -> svc.deleteStudent("NONEXISTENT"), "missing delete throws");

        // 7b. CSV import round-trip & atomic CsvFileStudentRepository persistence
        Path tmpCsv = Files.createTempFile("student-manager-test-", ".csv");
        try {
            Files.deleteIfExists(tmpCsv);
            CsvFileStudentRepository fileRepo1 = new CsvFileStudentRepository(tmpCsv);
            StudentService fileSvc1 = new StudentService(fileRepo1);
            int imported = fileSvc1.importCsv(csv);
            check(imported == 4, "importCsv parsed all 4 rows including quoted commas & neutralized formulas");

            CsvFileStudentRepository fileRepo2 = new CsvFileStudentRepository(tmpCsv);
            check(fileRepo2.findAll().size() == 4, "CsvFileStudentRepository reloads all 4 rows from disk");
            check(fileRepo2.findById("S202604").orElseThrow().getAddress().equals("addr, with \"quotes\""),
                    "CsvFileStudentRepository preserves quoted commas & quotes across reload");
        } finally {
            Files.deleteIfExists(tmpCsv);
        }

        // 8. Reproducible 10,000-record throughput benchmark
        InMemoryStudentRepository benchRepo = new InMemoryStudentRepository();
        StudentService benchSvc = new StudentService(benchRepo);
        int n = 10000;
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            benchSvc.createStudent(new Student(
                    String.format("STU%06d", i),
                    "Student_" + i,
                    (i % 2 == 0) ? "男" : "女",
                    18 + (i % 10),
                    "Dept_" + (i % 8),
                    "Dorm_" + (i % 50)
            ));
        }
        long insNs = System.nanoTime() - t0;

        long t1 = System.nanoTime();
        List<Student> found = benchSvc.search("Dept_3");
        long searchNs = System.nanoTime() - t1;
        check(found.size() == n / 8, "benchmark search count matches exact 1/8");

        System.out.printf("ALL %d CHECKS PASSED!%n", passed);
        System.out.printf("BENCHMARK (10,000 records): insert=%.2f ms (%.0f ops/s), full_search=%.2f ms (hits=%d)%n",
                insNs / 1e6, n / (insNs / 1e9), searchNs / 1e6, found.size());
    }
}
