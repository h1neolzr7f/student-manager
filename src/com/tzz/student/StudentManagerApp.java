package com.tzz.student;

import com.tzz.student.config.DbConfig;
import com.tzz.student.dao.CsvFileStudentRepository;
import com.tzz.student.dao.InMemoryStudentRepository;
import com.tzz.student.dao.StudentDao;
import com.tzz.student.dao.StudentRepository;
import com.tzz.student.model.Student;
import com.tzz.student.service.StudentService;
import com.tzz.student.ui.StudentFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class StudentManagerApp {
    public static void main(String[] args) throws Exception {
        boolean demoMode = "memory".equalsIgnoreCase(System.getenv("STUDENT_DB_MODE"));
        String localFile = System.getenv("STUDENT_LOCAL_CSV");
        boolean cliMode = false;
        String cliCmd = "list";
        String cliArg = "";

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--demo" -> demoMode = true;
                case "--local" -> {
                    if (i + 1 >= args.length) {
                        throw new IllegalArgumentException("--local requires a CSV file path");
                    }
                    localFile = args[++i];
                }
                case "--cli" -> {
                    cliMode = true;
                    if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                        cliCmd = args[++i];
                        if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                            cliArg = args[++i];
                        }
                    }
                }
                default -> {
                    // ignore unknown flags gracefully
                }
            }
        }

        StudentRepository repository = buildRepository(demoMode, localFile);

        if (cliMode) {
            runCli(new StudentService(repository), cliCmd, cliArg);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // fallback to default LAF
            }
            StudentFrame frame = new StudentFrame(repository);
            frame.setVisible(true);
        });
    }

    private static StudentRepository buildRepository(boolean demoMode, String localFile) throws SQLException {
        if (localFile != null && !localFile.trim().isEmpty()) {
            return new CsvFileStudentRepository(Path.of(localFile.trim()));
        }
        if (demoMode) {
            InMemoryStudentRepository mem = new InMemoryStudentRepository();
            mem.insert(new Student("2026001", "示例学生A", "女", 20, "计算机学院", "东校区"));
            mem.insert(new Student("2026002", "示例学生B", "男", 22, "软件学院", "西校区"));
            return mem;
        }
        return new StudentDao(DbConfig.load());
    }

    private static void runCli(StudentService service, String cmd, String arg) throws SQLException {
        switch (cmd) {
            case "list" -> {
                List<Student> all = service.listAll();
                for (Student s : all) {
                    System.out.println(s);
                }
            }
            case "search" -> {
                for (Student s : service.search(arg)) {
                    System.out.println(s);
                }
            }
            case "stats" -> {
                for (Map.Entry<String, Integer> e : service.countByDepartment().entrySet()) {
                    System.out.println(e.getKey() + ": " + e.getValue());
                }
            }
            case "export" -> System.out.print(service.exportCsv());
            default -> throw new IllegalArgumentException("Unknown --cli command: " + cmd + " (expected: list|search|stats|export)");
        }
    }
}
