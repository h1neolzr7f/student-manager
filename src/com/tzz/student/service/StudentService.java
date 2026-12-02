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

    /**
     * Parses RFC-4180 CSV content into validated Student objects.
     */
    public static List<Student> parseCsv(String csv) {
        List<Student> out = new java.util.ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) {
            return out;
        }
        String[] lines = csv.replace("\r\n", "\n").replace("\r", "\n").split("\n");
        int start = 0;
        if (lines.length > 0 && lines[0].toLowerCase().startsWith("id,name,sex,age")) {
            start = 1;
        }
        for (int idx = start; idx < lines.length; idx++) {
            String line = lines[idx].trim();
            if (line.isEmpty()) {
                continue;
            }
            List<String> cols = splitCsvLine(line);
            if (cols.size() < 6) {
                throw new IllegalArgumentException("CSV 第 " + (idx + 1) + " 行列数不足（需 6 列）");
            }
            int age;
            try {
                age = Integer.parseInt(cols.get(3).trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("CSV 第 " + (idx + 1) + " 行年龄不是有效整数");
            }
            Student s = new Student(
                    unneutralizeCell(cols.get(0)),
                    unneutralizeCell(cols.get(1)),
                    unneutralizeCell(cols.get(2)),
                    age,
                    unneutralizeCell(cols.get(4)),
                    unneutralizeCell(cols.get(5))
            );
            validate(s);
            out.add(s);
        }
        return out;
    }

    /**
     * Imports validated rows from RFC-4180 CSV into the repository (upserting existing IDs).
     */
    public int importCsv(String csv) throws SQLException {
        List<Student> students = parseCsv(csv);
        int imported = 0;
        for (Student s : students) {
            if (repository.findById(s.getId()).isPresent()) {
                repository.update(s);
            } else {
                repository.insert(s);
            }
            imported++;
        }
        return imported;
    }

    private static String unneutralizeCell(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.length() >= 2 && s.charAt(0) == '\'') {
            char next = s.charAt(1);
            if (next == '=' || next == '+' || next == '-' || next == '@') {
                return s.substring(1);
            }
        }
        return s;
    }

    private static List<String> splitCsvLine(String line) {
        List<String> cols = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                cols.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        cols.add(cur.toString());
        return cols;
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
