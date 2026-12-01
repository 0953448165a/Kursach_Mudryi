package ua.sumdu.mudryi.db;

import ua.sumdu.mudryi.model.Employee;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для таблиці employees. Усі SQL-запити з параметрами виконуються через PreparedStatement.
 */
public class EmployeeDao {

    private static final String BASE_SELECT =
            "SELECT e.id, e.last_name, e.first_name, e.middle_name, e.position, e.hire_date, "
                    + "       e.salary, e.email, e.department_id, d.name AS department_name "
                    + "FROM employees e "
                    + "JOIN departments d ON d.id = e.department_id ";

    private static final String SELECT_ALL =
            BASE_SELECT + "ORDER BY e.last_name, e.first_name";

    private static final String SELECT_BY_DEPARTMENT =
            BASE_SELECT + "WHERE e.department_id = ? ORDER BY e.last_name, e.first_name";

    private static final String SEARCH_BY_LAST_NAME =
            BASE_SELECT + "WHERE e.last_name ILIKE ? ORDER BY e.last_name, e.first_name";

    private static final String SELECT_BY_EMAIL =
            BASE_SELECT + "WHERE LOWER(e.email) = LOWER(?)";

    private static final String SELECT_BY_NATURAL_KEY =
            BASE_SELECT + "WHERE e.last_name = ? AND e.first_name = ? AND e.hire_date = ?";

    private static final String COUNT_BY_DEPARTMENT =
            "SELECT COUNT(*) FROM employees WHERE department_id = ?";

    private static final String INSERT =
            "INSERT INTO employees (last_name, first_name, middle_name, position, hire_date, salary, email, department_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE employees SET last_name = ?, first_name = ?, middle_name = ?, position = ?, hire_date = ?, "
                    + "salary = ?, email = ?, department_id = ? WHERE id = ?";

    private static final String DELETE =
            "DELETE FROM employees WHERE id = ?";

    /** Переведення всіх працівників одного підрозділу до іншого одним запитом. */
    private static final String TRANSFER_ALL =
            "UPDATE employees SET department_id = ? WHERE department_id = ?";

    public List<Employee> findAll(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SELECT_ALL)) {
            return readList(ps);
        }
    }

    public List<Employee> findByDepartment(Connection connection, int departmentId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SELECT_BY_DEPARTMENT)) {
            ps.setInt(1, departmentId);
            return readList(ps);
        }
    }

    public List<Employee> searchByLastName(Connection connection, String fragment) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SEARCH_BY_LAST_NAME)) {
            ps.setString(1, "%" + escapeLike(fragment.trim()) + "%");
            return readList(ps);
        }
    }

    public Employee findByEmail(Connection connection, String email) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SELECT_BY_EMAIL)) {
            ps.setString(1, email.trim());
            List<Employee> list = readList(ps);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    public Employee findByNaturalKey(Connection connection, Employee e) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SELECT_BY_NATURAL_KEY)) {
            ps.setString(1, e.getLastName());
            ps.setString(2, e.getFirstName());
            ps.setDate(3, Date.valueOf(e.getHireDate()));
            List<Employee> list = readList(ps);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    public int countByDepartment(Connection connection, int departmentId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(COUNT_BY_DEPARTMENT)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void insert(Connection connection, Employee employee) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            fillParameters(ps, employee);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    employee.setId(keys.getInt(1));
                }
            }
        }
    }

    public boolean update(Connection connection, Employee employee) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPDATE)) {
            fillParameters(ps, employee);
            ps.setInt(9, employee.getId());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean delete(Connection connection, int id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** @return кількість переведених працівників */
    public int transferAll(Connection connection, int fromDepartmentId, int toDepartmentId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(TRANSFER_ALL)) {
            ps.setInt(1, toDepartmentId);
            ps.setInt(2, fromDepartmentId);
            return ps.executeUpdate();
        }
    }

    private void fillParameters(PreparedStatement ps, Employee e) throws SQLException {
        ps.setString(1, e.getLastName());
        ps.setString(2, e.getFirstName());
        ps.setString(3, DepartmentDao.emptyToNull(e.getMiddleName()));
        ps.setString(4, e.getPosition());
        ps.setDate(5, Date.valueOf(e.getHireDate()));
        ps.setBigDecimal(6, e.getSalary());
        ps.setString(7, DepartmentDao.emptyToNull(e.getEmail()));
        ps.setInt(8, e.getDepartmentId());
    }

    private List<Employee> readList(PreparedStatement ps) throws SQLException {
        List<Employee> result = new ArrayList<Employee>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    private Employee map(ResultSet rs) throws SQLException {
        Date hireDate = rs.getDate("hire_date");
        return new Employee(
                rs.getInt("id"),
                rs.getString("last_name"),
                rs.getString("first_name"),
                rs.getString("middle_name"),
                rs.getString("position"),
                hireDate == null ? null : hireDate.toLocalDate(),
                rs.getBigDecimal("salary"),
                rs.getString("email"),
                rs.getInt("department_id"),
                rs.getString("department_name"));
    }

    /** Екранування спецсимволів LIKE, щоб «%» та «_» у запиті користувача шукались буквально. */
    static String escapeLike(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '%' || c == '_' || c == '\\') {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
