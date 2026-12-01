package ua.sumdu.mudryi.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import ua.sumdu.mudryi.db.ConnectionManager;
import ua.sumdu.mudryi.db.DepartmentDao;
import ua.sumdu.mudryi.db.EmployeeDao;
import ua.sumdu.mudryi.exception.AppException;
import ua.sumdu.mudryi.exception.DataAccessException;
import ua.sumdu.mudryi.exception.ValidationException;
import ua.sumdu.mudryi.model.DataPackage;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.Employee;
import ua.sumdu.mudryi.model.ImportResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Експорт даних про підрозділи та працівників у JSON-файл та імпорт із JSON-файла
 * (варіант 4, до 100 балів).
 * <p>
 * Зв'язок працівника з підрозділом у файлі задається назвою підрозділу (departmentName),
 * а не числовим id, тому файл можна імпортувати в іншу базу даних.
 * Імпорт виконується в одній транзакції: при будь-якій помилці зміни скасовуються.
 */
public class JsonExchangeService {

    private final ConnectionManager connectionManager;
    private final DepartmentDao departmentDao;
    private final EmployeeDao employeeDao;
    private final Gson gson;

    public JsonExchangeService(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
        this.departmentDao = new DepartmentDao();
        this.employeeDao = new EmployeeDao();
        this.gson = createGson();
    }

    public static Gson createGson() {
        return new GsonBuilder()
                .setPrettyPrinting()
                .disableHtmlEscaping()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .create();
    }

    // ------------------------------------------------------------------ експорт

    /** @return кількість експортованих [підрозділів, працівників] */
    public int[] exportToFile(Path file) {
        DataPackage data = new DataPackage();
        try (Connection c = connectionManager.getConnection()) {
            data.setDepartments(departmentDao.findAll(c));
            data.setEmployees(employeeDao.findAll(c));
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати дані для експорту.", e);
        }
        data.setExportedAt(LocalDateTime.now().withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        try {
            Files.writeString(file, toJson(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AppException("Не вдалося записати файл " + file.getFileName() + ": " + e.getMessage(), e);
        }
        return new int[]{data.getDepartments().size(), data.getEmployees().size()};
    }

    public String toJson(DataPackage data) {
        return gson.toJson(data);
    }

    // ------------------------------------------------------------------ імпорт

    public ImportResult importFromFile(Path file) {
        String json;
        try {
            json = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AppException("Не вдалося прочитати файл " + file.getFileName() + ": " + e.getMessage(), e);
        }
        DataPackage data = parseAndValidate(json);
        return importData(data);
    }

    /**
     * Розбирає JSON та перевіряє всі записи. Не звертається до БД.
     *
     * @throws ValidationException якщо файл не є коректним JSON або містить некоректні записи
     */
    public DataPackage parseAndValidate(String json) {
        DataPackage data;
        try {
            data = gson.fromJson(json, DataPackage.class);
        } catch (JsonParseException e) {
            throw new ValidationException("Файл не є коректним JSON: " + rootMessage(e));
        }
        if (data == null) {
            throw new ValidationException("Файл порожній.");
        }
        if (data.getDepartments() == null) {
            data.setDepartments(new ArrayList<Department>());
        }
        if (data.getEmployees() == null) {
            data.setEmployees(new ArrayList<Employee>());
        }
        if (data.getDepartments().isEmpty() && data.getEmployees().isEmpty()) {
            throw new ValidationException("У файлі немає ні підрозділів, ні працівників.");
        }

        List<String> errors = new ArrayList<String>();
        for (int i = 0; i < data.getDepartments().size(); i++) {
            Department d = data.getDepartments().get(i);
            try {
                Validator.validateDepartment(d);
            } catch (ValidationException ex) {
                addPrefixed(errors, "Підрозділ №" + (i + 1), ex);
            }
        }
        for (int i = 0; i < data.getEmployees().size(); i++) {
            Employee e = data.getEmployees().get(i);
            if (e == null) {
                errors.add("Працівник №" + (i + 1) + ": порожній запис.");
                continue;
            }
            String prefix = "Працівник №" + (i + 1) + " (" + e.getLastName() + ")";
            if (e.getDepartmentName() == null || e.getDepartmentName().isBlank()) {
                errors.add(prefix + ": не вказано назву підрозділу (departmentName).");
            }
            int realDepartmentId = e.getDepartmentId();
            e.setDepartmentId(1); // id визначається за назвою під час імпорту; тут перевіряємо решту полів
            try {
                Validator.validateEmployee(e);
            } catch (ValidationException ex) {
                addPrefixed(errors, prefix, ex);
            }
            e.setDepartmentId(realDepartmentId);
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return data;
    }

    private ImportResult importData(DataPackage data) {
        ImportResult result = new ImportResult();
        try (Connection c = connectionManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                for (Department d : data.getDepartments()) {
                    importDepartment(c, d, result);
                }
                for (Employee e : data.getEmployees()) {
                    importEmployee(c, e, result);
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Імпорт скасовано, зміни в БД не внесено.", e);
        }
        return result;
    }

    private void importDepartment(Connection c, Department d, ImportResult result) throws SQLException {
        d.setName(d.getName().trim());
        Department existing = departmentDao.findByName(c, d.getName());
        if (existing == null) {
            d.setId(0);
            departmentDao.insert(c, d);
            result.departmentAdded();
        } else {
            d.setId(existing.getId());
            departmentDao.update(c, d);
            result.departmentUpdated();
        }
    }

    private void importEmployee(Connection c, Employee e, ImportResult result) throws SQLException {
        Department department = departmentDao.findByName(c, e.getDepartmentName());
        if (department == null) {
            throw new ValidationException("Працівник " + e.getFullName() + ": підрозділ «" + e.getDepartmentName()
                    + "» не знайдено ні у файлі, ні в базі даних. Імпорт скасовано.");
        }
        e.setDepartmentId(department.getId());
        Employee existing = null;
        if (e.getEmail() != null && !e.getEmail().isBlank()) {
            existing = employeeDao.findByEmail(c, e.getEmail());
        }
        if (existing == null) {
            existing = employeeDao.findByNaturalKey(c, e);
        }
        if (existing == null) {
            e.setId(0);
            employeeDao.insert(c, e);
            result.employeeAdded();
        } else {
            e.setId(existing.getId());
            employeeDao.update(c, e);
            result.employeeUpdated();
        }
    }

    private static void addPrefixed(List<String> errors, String prefix, ValidationException ex) {
        for (String err : ex.getErrors()) {
            errors.add(prefix + ": " + err);
        }
    }

    private static String rootMessage(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null) {
            cur = cur.getCause();
        }
        return cur.getMessage();
    }

    /** Серіалізація LocalDate у формат ISO (yyyy-MM-dd). */
    static class LocalDateAdapter extends TypeAdapter<LocalDate> {
        @Override
        public void write(JsonWriter out, LocalDate value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value.toString());
            }
        }

        @Override
        public LocalDate read(JsonReader in) throws IOException {
            if (in.peek() == JsonToken.NULL) {
                in.nextNull();
                return null;
            }
            String text = in.nextString();
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                throw new JsonParseException("некоректна дата «" + text + "», очікується формат РРРР-ММ-ДД", e);
            }
        }
    }
}
