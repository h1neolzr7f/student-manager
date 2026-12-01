package com.tzz.student;

import com.tzz.student.config.DbConfig;
import com.tzz.student.dao.InMemoryStudentRepository;
import com.tzz.student.dao.StudentDao;
import com.tzz.student.dao.StudentRepository;
import com.tzz.student.model.Student;
import com.tzz.student.ui.StudentFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.sql.SQLException;
import java.util.Arrays;

public class StudentManagerApp {
    public static void main(String[] args) {
        boolean demoMode = Arrays.asList(args).contains("--demo")
                || "memory".equalsIgnoreCase(System.getenv("STUDENT_DB_MODE"));

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // 使用默认外观即可
            }
            StudentRepository repository;
            if (demoMode) {
                InMemoryStudentRepository mem = new InMemoryStudentRepository();
                try {
                    mem.insert(new Student("2026001", "示例学生A", "女", 20, "计算机学院", "东校区"));
                    mem.insert(new Student("2026002", "示例学生B", "男", 22, "软件学院", "西校区"));
                } catch (SQLException ignored) {
                }
                repository = mem;
            } else {
                repository = new StudentDao(DbConfig.load());
            }
            StudentFrame frame = new StudentFrame(repository);
            frame.setVisible(true);
        });
    }
}
