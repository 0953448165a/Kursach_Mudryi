package ua.sumdu.mudryi.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.mudryi.db.ConnectionManager;
import ua.sumdu.mudryi.exception.ValidationException;
import ua.sumdu.mudryi.model.DataPackage;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Перевірка формату JSON та валідації файлу імпорту (без підключення до БД).
 */
class JsonExchangeServiceTest {

    private final JsonExchangeService service =
            new JsonExchangeService(new ConnectionManager("localhost", 5432, "test", "test", ""));

    private static DataPackage sample() {
        DataPackage data = new DataPackage();
        data.getDepartments().add(new Department(1, "Відділ розробки ПЗ", "Корпус Б", "+380542123402"));
        data.getEmployees().add(new Employee(7, "Мудрий", "Ярослав", "Валерійович", "Java-розробник",
                LocalDate.of(2024, 2, 29), new BigDecimal("45000.50"), "mudryi@company.ua", 1, "Відділ розробки ПЗ"));
        return data;
    }

    @Test
    void roundTripPreservesAllFields() {
        String json = service.toJson(sample());
        assertTrue(json.contains("\"hireDate\": \"2024-02-29\""), json);
        assertTrue(json.contains("Відділ розробки ПЗ"), "кирилиця не повинна екрануватися");

        DataPackage restored = service.parseAndValidate(json);
        assertEquals(1, restored.getDepartments().size());
        Employee e = restored.getEmployees().get(0);
        assertEquals("Мудрий", e.getLastName());
        assertEquals(LocalDate.of(2024, 2, 29), e.getHireDate());
        assertEquals(new BigDecimal("45000.50"), e.getSalary());
        assertEquals("Відділ розробки ПЗ", e.getDepartmentName());
    }

    @Test
    void invalidJsonIsReported() {
        ValidationException ex = assertThrows(ValidationException.class, () -> service.parseAndValidate("{ not json"));
        assertTrue(ex.getMessage().contains("JSON"));
    }

    @Test
    void emptyFileIsRejected() {
        assertThrows(ValidationException.class, () -> service.parseAndValidate(""));
        assertThrows(ValidationException.class, () -> service.parseAndValidate("{}"));
    }

    @Test
    void badDateFormatIsReported() {
        String json = "{\"employees\":[{\"lastName\":\"Іваненко\",\"firstName\":\"Петро\",\"position\":\"Тестувальник\","
                + "\"hireDate\":\"01.02.2020\",\"salary\":20000,\"departmentName\":\"QA\"}]}";
        ValidationException ex = assertThrows(ValidationException.class, () -> service.parseAndValidate(json));
        assertTrue(ex.getMessage().contains("01.02.2020"), ex.getMessage());
    }

    @Test
    void recordErrorsAreNumbered() {
        String json = "{\"departments\":[{\"name\":\"\"}],"
                + "\"employees\":[{\"lastName\":\"Іваненко\",\"firstName\":\"Петро\",\"position\":\"Тестувальник\","
                + "\"hireDate\":\"2020-02-01\",\"salary\":-1}]}";
        ValidationException ex = assertThrows(ValidationException.class, () -> service.parseAndValidate(json));
        assertTrue(ex.getMessage().contains("Підрозділ №1"));
        assertTrue(ex.getMessage().contains("Працівник №1"));
        assertTrue(ex.getMessage().contains("departmentName"));
        assertTrue(ex.getMessage().contains("більшою за 0"));
    }
}
