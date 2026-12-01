package com.tzz.student.service;

import com.tzz.student.dao.StudentRepository;
import com.tzz.student.model.Student;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Domain service providing strict validation, analytics, and formula-injection-safe CSV export.
 */
public class StudentService {
    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{2,32}$");
    private static final Set<String> VALID_SEX = Set.of("男", "女", "M", "F", "其他");

    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    public static void validate(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("学生对象不能为空");
        }
        if (student.getId() == null || !ID_PATTERN.matcher(student.getId().trim()).matches()) {
            throw new IllegalArgumentException("学号格式无效（需 2-32 位字母/数字/下划线/连字符）");
        }
        if (student.getName() == null || student.getName().trim().isEmpty() || student.getName().trim().length() > 64) {
            throw new IllegalArgumentException("姓名不能为空且不超过 64 字符");
        }
        if (student.getSex() == null || !VALID_SEX.contains(student.getSex().trim())) {
            throw new IllegalArgumentException("性别仅支持：男 / 女 / M / F / 其他");
        }
        if (student.getAge() < 5 || student.getAge() > 120) {
            throw new IllegalArgumentException("年龄必须在 5 到 120 之间");
        }
        if (student.getDept() == null || student.getDept().trim().isEmpty()) {
            throw new IllegalArgumentException("院系不能为空");
        }
    }

    public void createStudent(Student student) throws SQLException {
        validate(student);
        repository.insert(student);
    }

    public void updateStudent(Student student) throws SQLException {
        validate(student);
        repository.update(student);
    }

    public void deleteStudent(String id) throws SQLException {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("学号不能为空");
        }
        repository.deleteById(id.trim());
    }

    public Optional<Student> findById(String id) throws SQLException {
        return repository.findById(id);
    }

    public List<Student> listAll() throws SQLException {
        return repository.findAll();
    }

    public List<Student> findOlderThan(int age) throws SQLException {
        return repository.findOlderThan(age);
    }

    public List<Student> search(String keyword) throws SQLException {
        return repository.searchByKeyword(keyword);
    }

    public Map<String, Integer> countByDepartment() throws SQLException {
        Map<String, Integer> stats = new TreeMap<>();
        for (Student s : repository.findAll()) {
            stats.merge(s.getDept(), 1, Integer::sum);
        }
        return stats;
    }

    /**
     * Exports students to RFC-4180 CSV while neutralizing spreadsheet formula injection (=, +, -, @).
     */
    public String exportCsv() throws SQLException {
        StringBuilder sb = new StringBuilder("id,name,sex,age,dept,address\n");
        for (Student s : repository.findAll()) {
            sb.append(csvCell(s.getId())).append(',')
                    .append(csvCell(s.getName())).append(',')
                    .append(csvCell(s.getSex())).append(',')
                    .append(s.getAge()).append(',')
                    .append(csvCell(s.getDept())).append(',')
                    .append(csvCell(s.getAddress())).append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String raw) {
        String s = raw == null ? "" : raw;
        if (!s.isEmpty()) {
            char c = s.charAt(0);
            if (c == '=' || c == '+' || c == '-' || c == '@' || c == '\t' || c == '\r') {
                s = "'" + s;
            }
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
