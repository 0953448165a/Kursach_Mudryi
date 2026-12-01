package ua.sumdu.mudryi.ui;

import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import javafx.util.StringConverter;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.Employee;
import ua.sumdu.mudryi.service.Validator;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Consumer;

/**
 * Діалог додавання / редагування працівника.
 */
public class EmployeeDialog extends FormDialog<Employee> {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final Employee source;
    private final TextField lastNameField = new TextField();
    private final TextField firstNameField = new TextField();
    private final TextField middleNameField = new TextField();
    private final TextField positionField = new TextField();
    private final DatePicker hireDatePicker = new DatePicker();
    private final TextField salaryField = new TextField();
    private final TextField emailField = new TextField();
    private final ComboBox<Department> departmentBox = new ComboBox<Department>();

    public EmployeeDialog(Window owner, Employee source, List<Department> departments,
                          Department preselected, Consumer<Employee> saver) {
        super(owner, source == null ? "Новий працівник" : "Редагування працівника", saver);
        this.source = source;

        hireDatePicker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_FORMAT.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DATE_FORMAT);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        hireDatePicker.setPromptText("дд.мм.рррр");
        hireDatePicker.setMaxWidth(Double.MAX_VALUE);
        salaryField.setPromptText("грн, наприклад 25000,00");
        emailField.setPromptText("name@company.ua");
        departmentBox.getItems().setAll(departments);
        departmentBox.setMaxWidth(Double.MAX_VALUE);
        departmentBox.setPromptText("оберіть підрозділ");

        addRow(0, "Прізвище *:", lastNameField);
        addRow(1, "Ім'я *:", firstNameField);
        addRow(2, "По батькові:", middleNameField);
        addRow(3, "Посада *:", positionField);
        addRow(4, "Дата прийняття *:", hireDatePicker);
        addRow(5, "Зарплата, грн *:", salaryField);
        addRow(6, "E-mail:", emailField);
        addRow(7, "Підрозділ *:", departmentBox);

        if (source != null) {
            lastNameField.setText(source.getLastName());
            firstNameField.setText(source.getFirstName());
            middleNameField.setText(source.getMiddleName());
            positionField.setText(source.getPosition());
            hireDatePicker.setValue(source.getHireDate());
            salaryField.setText(source.getSalary() == null ? "" : source.getSalary().toPlainString());
            emailField.setText(source.getEmail());
            selectDepartment(source.getDepartmentId());
        } else {
            hireDatePicker.setValue(LocalDate.now());
            if (preselected != null) {
                selectDepartment(preselected.getId());
            }
        }
        setOnShown(e -> lastNameField.requestFocus());
    }

    private void selectDepartment(int id) {
        for (Department d : departmentBox.getItems()) {
            if (d.getId() == id) {
                departmentBox.getSelectionModel().select(d);
                return;
            }
        }
    }

    @Override
    protected Employee collect() {
        Employee e = source == null ? new Employee() : source.copy();
        e.setLastName(lastNameField.getText());
        e.setFirstName(firstNameField.getText());
        e.setMiddleName(middleNameField.getText());
        e.setPosition(positionField.getText());
        // текст, набраний вручну у DatePicker, без натискання Enter ще не потрапив у value
        e.setHireDate(hireDatePicker.getConverter().fromString(hireDatePicker.getEditor().getText()));
        e.setSalary(Validator.parseSalary(salaryField.getText()));
        e.setEmail(emailField.getText());
        Department d = departmentBox.getValue();
        e.setDepartmentId(d == null ? 0 : d.getId());
        e.setDepartmentName(d == null ? null : d.getName());
        return e;
    }

    // доступ до полів для автоматизованого формування скріншотів
    public void fill(String last, String first, String middle, String position, String date,
                     String salary, String email) {
        lastNameField.setText(last);
        firstNameField.setText(first);
        middleNameField.setText(middle);
        positionField.setText(position);
        hireDatePicker.getEditor().setText(date);
        salaryField.setText(salary);
        emailField.setText(email);
    }
}
