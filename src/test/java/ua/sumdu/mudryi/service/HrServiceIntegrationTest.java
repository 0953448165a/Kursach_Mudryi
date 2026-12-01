package ua.sumdu.mudryi.service;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import ua.sumdu.mudryi.db.ConnectionManager;
import ua.sumdu.mudryi.exception.BusinessRuleException;
import ua.sumdu.mudryi.exception.ValidationException;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.DepartmentStatistics;
import ua.sumdu.mudryi.model.Employee;
import ua.sumdu.mudryi.model.ImportResult;
import ua.sumdu.mudryi.model.SalaryFundReport;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Інтеграційні тести з реальною БД PostgreSQL.
 * Виконуються лише якщо задано змінну середовища KURSACH_DB_PASSWORD
 * (та, за потреби, KURSACH_DB_PORT, KURSACH_DB_NAME, KURSACH_DB_USER). Тести створюють власні
 * тимчасові підрозділи з префіксом «TEST » і видаляють їх після завершення.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HrServiceIntegrationTest {

    private static HrService service;
    private static JsonExchangeService exchange;
    private static Department source;
    private static Department target;

    @BeforeAll
    static void connect() {
        String password = System.getenv("KURSACH_DB_PASSWORD");
        assumeTrue(password != null, "KURSACH_DB_PASSWORD не задано — інтеграційні тести пропущено");
        String db = envOr("KURSACH_DB_NAME", "kursach_hr");
        String user = envOr("KURSACH_DB_USER", "postgres");
        int port = Integer.parseInt(envOr("KURSACH_DB_PORT", "5432"));
        ConnectionManager cm = new ConnectionManager("localhost", port, db, user, password);
        cm.testConnection();
        service = new HrService(cm);
        exchange = new JsonExchangeService(cm);
        cleanUp();
    }

    @AfterAll
    static void cleanUp() {
        if (service == null) {
            return;
        }
        for (Employee e : service.getEmployees()) {
            if (e.getDepartmentName().startsWith("TEST ")) {
                service.deleteEmployee(e);
            }
        }
        for (Department d : service.getDepartments()) {
            if (d.getName().startsWith("TEST ")) {
                service.deleteDepartment(d);
            }
        }
    }

    private static String envOr(String name, String def) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? def : v;
    }

    private static Employee employee(String lastName, String salary, Department d) {
        return new Employee(0, lastName, "Тест", null, "Тестувальник", LocalDate.of(2022, 1, 10),
                new BigDecimal(salary), null, d.getId(), d.getName());
    }

    private static DepartmentStatistics statOf(int id) {
        for (DepartmentStatistics s : service.getDepartmentStatistics()) {
            if (s.getDepartmentId() == id) {
                return s;
            }
        }
        return null;
    }

    @Test
    @Order(1)
    void createDepartmentsAndEmployees() {
        source = new Department(0, "TEST Джерело", "к. 1", null);
        target = new Department(0, "TEST Ціль", "к. 2", null);
        service.saveDepartment(source);
        service.saveDepartment(target);
        assertTrue(source.getId() > 0);

        service.saveEmployee(employee("Перший", "10000", source));
        service.saveEmployee(employee("Другий", "20000", source));
        service.saveEmployee(employee("Третій", "30000", target));

        assertEquals(2, statOf(source.getId()).getEmployeeCount());
        assertEquals(0, new BigDecimal("30000").compareTo(statOf(source.getId()).getSalaryFund()));
    }

    @Test
    @Order(2)
    void duplicateDepartmentNameIsRejected() {
        assertThrows(ValidationException.class,
                () -> service.saveDepartment(new Department(0, "test джерело", null, null)));
    }

    @Test
    @Order(3)
    void departmentWithEmployeesCannotBeDeleted() {
        assertThrows(BusinessRuleException.class, () -> service.deleteDepartment(source));
    }

    @Test
    @Order(4)
    void updateEmployee() {
        Employee e = null;
        for (Employee candidate : service.getEmployeesOfDepartment(source.getId())) {
            if ("Перший".equals(candidate.getLastName())) {
                e = candidate;
            }
        }
        assertNotNull(e);
        e.setSalary(new BigDecimal("15000")); // 10000 -> 15000, фонд 30000 -> 35000
        service.saveEmployee(e);
        assertEquals(0, new BigDecimal("35000").compareTo(statOf(source.getId()).getSalaryFund()));
    }

    @Test
    @Order(5)
    void transferAllEmployees() {
        int moved = service.transferAllEmployees(source, target);
        assertEquals(2, moved);
        assertEquals(0, statOf(source.getId()).getEmployeeCount());
        assertEquals(3, statOf(target.getId()).getEmployeeCount());
        assertThrows(ValidationException.class, () -> service.transferAllEmployees(target, target));
    }

    @Test
    @Order(6)
    void salaryFundSharesSumToHundred() {
        SalaryFundReport report = service.getSalaryFundReport();
        double sum = 0;
        for (DepartmentStatistics s : report.getRows()) {
            sum += s.getSharePercent();
        }
        assertEquals(100.0, sum, 0.1);
    }

    @Test
    @Order(7)
    void exportAndReimportJson() throws Exception {
        Path file = Files.createTempFile("hr_export", ".json");
        int[] counts = exchange.exportToFile(file);
        assertTrue(counts[0] >= 2 && counts[1] >= 3);
        ImportResult result = exchange.importFromFile(file);
        // повторний імпорт того самого файлу лише оновлює записи, не створюючи дублікатів
        assertEquals(0, result.getDepartmentsAdded());
        assertEquals(0, result.getEmployeesAdded());
        assertEquals(counts[1], result.getEmployeesUpdated());
        Files.deleteIfExists(file);
    }

    @Test
    @Order(8)
    void importWithUnknownDepartmentIsRolledBack() throws Exception {
        int before = service.getEmployees().size();
        Path file = Files.createTempFile("hr_bad", ".json");
        Files.writeString(file, "{\"employees\":["
                + "{\"lastName\":\"Імпортований\",\"firstName\":\"Тест\",\"position\":\"QA\",\"hireDate\":\"2021-01-01\","
                + "\"salary\":1000,\"departmentName\":\"TEST Ціль\"},"
                + "{\"lastName\":\"Сирота\",\"firstName\":\"Тест\",\"position\":\"QA\",\"hireDate\":\"2021-01-01\","
                + "\"salary\":1000,\"departmentName\":\"TEST Не існує\"}]}");
        assertThrows(ValidationException.class, () -> exchange.importFromFile(file));
        assertEquals(before, service.getEmployees().size(), "перший запис мав бути відкочений");
        Files.deleteIfExists(file);
    }

    @Test
    @Order(9)
    void searchByLastNameFragment() {
        List<Employee> found = service.searchEmployeesByLastName("ерш");
        assertNotNull(found);
        boolean hasFirst = false;
        for (Employee e : found) {
            if ("Перший".equals(e.getLastName())) {
                hasFirst = true;
            }
        }
        assertTrue(hasFirst);
    }
}
