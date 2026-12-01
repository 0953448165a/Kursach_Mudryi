package ua.sumdu.mudryi.db;

import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.DepartmentStatistics;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для таблиці departments. Усі методи приймають Connection,
 * щоб сервісний шар міг об'єднувати кілька операцій в одну транзакцію.
 */
public class DepartmentDao {

    private static final String SELECT_ALL =
            "SELECT id, name, location, phone FROM departments ORDER BY name";

    private static final String SELECT_BY_ID =
            "SELECT id, name, location, phone FROM departments WHERE id = ?";

    private static final String SELECT_BY_NAME =
            "SELECT id, name, location, phone FROM departments WHERE LOWER(name) = LOWER(?)";

    /** Підрозділи з кількістю працівників та фондом зарплати (LEFT JOIN — враховує і порожні підрозділи). */
    private static final String SELECT_STATISTICS =
            "SELECT d.id, d.name, d.location, d.phone, "
                    + "       COUNT(e.id) AS employee_count, "
                    + "       COALESCE(SUM(e.salary), 0) AS salary_fund "
                    + "FROM departments d "
                    + "LEFT JOIN employees e ON e.department_id = d.id "
                    + "GROUP BY d.id, d.name, d.location, d.phone "
                    + "ORDER BY d.name";

    private static final String INSERT =
            "INSERT INTO departments (name, location, phone) VALUES (?, ?, ?)";

    private static final String UPDATE =
            "UPDATE departments SET name = ?, location = ?, phone = ? WHERE id = ?";

    private static final String DELETE =
            "DELETE FROM departments WHERE id = ?";

    public List<Department> findAll(Connection connection) throws SQLException {
        List<Department> result = new ArrayList<Department>();
        try (PreparedStatement ps = connection.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    public Department findById(Connection connection, int id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public Department findByName(Connection connection, String name) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SELECT_BY_NAME)) {
            ps.setString(1, name.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<DepartmentStatistics> findAllWithStatistics(Connection connection) throws SQLException {
        List<DepartmentStatistics> result = new ArrayList<DepartmentStatistics>();
        try (PreparedStatement ps = connection.prepareStatement(SELECT_STATISTICS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Department department = map(rs);
                int count = rs.getInt("employee_count");
                BigDecimal fund = rs.getBigDecimal("salary_fund");
                result.add(new DepartmentStatistics(department, count, fund));
            }
        }
        return result;
    }

    /** Додає підрозділ і записує згенерований id в об'єкт. */
    public void insert(Connection connection, Department department) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            fillParameters(ps, department);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    department.setId(keys.getInt(1));
                }
            }
        }
    }

    public boolean update(Connection connection, Department department) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPDATE)) {
            fillParameters(ps, department);
            ps.setInt(4, department.getId());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean delete(Connection connection, int id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private void fillParameters(PreparedStatement ps, Department department) throws SQLException {
        ps.setString(1, department.getName());
        ps.setString(2, emptyToNull(department.getLocation()));
        ps.setString(3, emptyToNull(department.getPhone()));
    }

    private Department map(ResultSet rs) throws SQLException {
        return new Department(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("location"),
                rs.getString("phone"));
    }

    static String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
