package ua.sumdu.mudryi.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.mudryi.exception.ValidationException;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidatorTest {

    private static Employee validEmployee() {
        return new Employee(0, "Мудрий", "Ярослав", "Валерійович", "Java-розробник",
                LocalDate.of(2023, 9, 1), new BigDecimal("35000.00"), "mudryi@company.ua", 1, "Відділ розробки ПЗ");
    }

    @Test
    void validEmployeePasses() {
        assertDoesNotThrow(() -> Validator.validateEmployee(validEmployee()));
    }

    @Test
    void apostropheAndHyphenInNamesAreAllowed() {
        Employee e = validEmployee();
        e.setLastName("Сем'янів-Коваль");
        e.setFirstName("Мар’яна");
        assertDoesNotThrow(() -> Validator.validateEmployee(e));
    }

    @Test
    void allErrorsAreCollectedTogether() {
        Employee e = validEmployee();
        e.setLastName("");
        e.setFirstName("Ivan1");
        e.setSalary(new BigDecimal("-5"));
        e.setEmail("not-an-email");
        e.setDepartmentId(0);
        ValidationException ex = assertThrows(ValidationException.class, () -> Validator.validateEmployee(e));
        assertEquals(5, ex.getErrors().size());
    }

    @Test
    void futureHireDateIsRejected() {
        Employee e = validEmployee();
        e.setHireDate(LocalDate.now().plusDays(1));
        assertThrows(ValidationException.class, () -> Validator.validateEmployee(e));
    }

    @Test
    void salaryUpperBoundAndScale() {
        Employee e = validEmployee();
        e.setSalary(new BigDecimal("1000000.01"));
        assertThrows(ValidationException.class, () -> Validator.validateEmployee(e));
        e.setSalary(new BigDecimal("100.123"));
        assertThrows(ValidationException.class, () -> Validator.validateEmployee(e));
        e.setSalary(new BigDecimal("1000000"));
        assertDoesNotThrow(() -> Validator.validateEmployee(e));
    }

    @Test
    void parseSalaryAcceptsCommaAndSpaces() {
        assertEquals(new BigDecimal("25000.50"), Validator.parseSalary(" 25 000,50 "));
        assertEquals(new BigDecimal("1200"), Validator.parseSalary("1200"));
        assertThrows(ValidationException.class, () -> Validator.parseSalary("двадцять"));
        assertThrows(ValidationException.class, () -> Validator.parseSalary("  "));
    }

    @Test
    void departmentValidation() {
        assertDoesNotThrow(() -> Validator.validateDepartment(new Department(0, "Бухгалтерія", "к. 101", "+380542123401")));
        assertThrows(ValidationException.class, () -> Validator.validateDepartment(new Department(0, " ", null, null)));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> Validator.validateDepartment(new Department(0, "Відділ", null, "tel:abc")));
        assertTrue(ex.getMessage().contains("Телефон"));
    }

    @Test
    void parsePort() {
        assertEquals(5432, Validator.parsePort("5432"));
        assertThrows(ValidationException.class, () -> Validator.parsePort("abc"));
        assertThrows(ValidationException.class, () -> Validator.parsePort("70000"));
    }
}
