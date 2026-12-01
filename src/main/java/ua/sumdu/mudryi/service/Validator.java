package ua.sumdu.mudryi.service;

import ua.sumdu.mudryi.exception.ValidationException;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Перевірка коректності даних перед записом у БД.
 * Збирає всі помилки та кидає один ValidationException зі списком.
 */
public final class Validator {

    /** Літери (укр./лат.), апостроф, дефіс, пробіл. */
    private static final Pattern PERSON_NAME = Pattern.compile("[\\p{L}][\\p{L}'’ʼ\\- ]*");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9()\\- ]{5,20}");
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}");

    public static final BigDecimal MAX_SALARY = new BigDecimal("1000000");
    public static final LocalDate MIN_HIRE_DATE = LocalDate.of(1950, 1, 1);

    private Validator() {
    }

    public static void validateDepartment(Department d) {
        List<String> errors = new ArrayList<String>();
        if (d == null) {
            throw new ValidationException("Підрозділ не задано.");
        }
        if (isBlank(d.getName())) {
            errors.add("Назва підрозділу обов'язкова.");
        } else if (d.getName().trim().length() > 100) {
            errors.add("Назва підрозділу не може бути довшою за 100 символів.");
        }
        if (!isBlank(d.getLocation()) && d.getLocation().trim().length() > 100) {
            errors.add("Розташування не може бути довшим за 100 символів.");
        }
        if (!isBlank(d.getPhone()) && !PHONE.matcher(d.getPhone().trim()).matches()) {
            errors.add("Телефон має містити 5–20 символів: цифри, пробіли, дужки, дефіс, необов'язковий «+» на початку.");
        }
        throwIfAny(errors);
    }

    public static void validateEmployee(Employee e) {
        List<String> errors = new ArrayList<String>();
        if (e == null) {
            throw new ValidationException("Працівника не задано.");
        }
        checkPersonName(e.getLastName(), "Прізвище", true, errors);
        checkPersonName(e.getFirstName(), "Ім'я", true, errors);
        checkPersonName(e.getMiddleName(), "По батькові", false, errors);

        if (isBlank(e.getPosition())) {
            errors.add("Посада обов'язкова.");
        } else if (e.getPosition().trim().length() > 100) {
            errors.add("Посада не може бути довшою за 100 символів.");
        }

        if (e.getHireDate() == null) {
            errors.add("Дата прийняття на роботу обов'язкова.");
        } else if (e.getHireDate().isAfter(LocalDate.now())) {
            errors.add("Дата прийняття на роботу не може бути в майбутньому.");
        } else if (e.getHireDate().isBefore(MIN_HIRE_DATE)) {
            errors.add("Дата прийняття на роботу не може бути раніше 01.01.1950.");
        }

        if (e.getSalary() == null) {
            errors.add("Заробітна плата обов'язкова.");
        } else if (e.getSalary().signum() <= 0) {
            errors.add("Заробітна плата має бути більшою за 0.");
        } else if (e.getSalary().compareTo(MAX_SALARY) > 0) {
            errors.add("Заробітна плата не може перевищувати 1 000 000 грн.");
        } else if (e.getSalary().scale() > 2) {
            errors.add("Заробітна плата може мати не більше двох знаків після коми.");
        }

        if (!isBlank(e.getEmail())) {
            String email = e.getEmail().trim();
            if (email.length() > 100 || !EMAIL.matcher(email).matches()) {
                errors.add("Некоректний e-mail (приклад: name@company.ua).");
            }
        }

        if (e.getDepartmentId() <= 0) {
            errors.add("Оберіть підрозділ.");
        }
        throwIfAny(errors);
    }

    /**
     * Перетворює рядок, введений користувачем, на суму. Допускає кому як десятковий роздільник
     * та пробіли між розрядами («25 000,50»).
     */
    public static BigDecimal parseSalary(String text) {
        if (isBlank(text)) {
            throw new ValidationException("Заробітна плата обов'язкова.");
        }
        String normalized = text.trim().replace(" ", "").replace(" ", "").replace(',', '.');
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            throw new ValidationException("Заробітна плата має бути числом, наприклад 25000 або 25000,50.");
        }
    }

    /** Перетворює номер порту сервера БД, введений на екрані входу. */
    public static int parsePort(String text) {
        try {
            int port = Integer.parseInt(text.trim());
            if (port < 1 || port > 65535) {
                throw new ValidationException("Порт має бути числом від 1 до 65535.");
            }
            return port;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Порт має бути цілим числом (за замовчуванням 5432).");
        }
    }

    private static void checkPersonName(String value, String field, boolean required, List<String> errors) {
        if (isBlank(value)) {
            if (required) {
                errors.add(field + " обов'язкове.");
            }
            return;
        }
        String v = value.trim();
        if (v.length() < 2 || v.length() > 50) {
            errors.add(field + ": довжина має бути від 2 до 50 символів.");
        } else if (!PERSON_NAME.matcher(v).matches()) {
            errors.add(field + ": допускаються лише літери, апостроф, дефіс та пробіл.");
        }
    }

    private static void throwIfAny(List<String> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
