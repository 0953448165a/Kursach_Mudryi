package ua.sumdu.mudryi.ui;

import javafx.scene.control.TextField;
import javafx.stage.Window;
import ua.sumdu.mudryi.model.Department;

import java.util.function.Consumer;

/**
 * Діалог додавання / редагування підрозділу.
 */
public class DepartmentDialog extends FormDialog<Department> {

    private final Department source;
    private final TextField nameField = new TextField();
    private final TextField locationField = new TextField();
    private final TextField phoneField = new TextField();

    public DepartmentDialog(Window owner, Department source, Consumer<Department> saver) {
        super(owner, source == null ? "Новий підрозділ" : "Редагування підрозділу", saver);
        this.source = source;
        nameField.setPromptText("наприклад, Відділ продажів");
        locationField.setPromptText("корпус, кімната");
        phoneField.setPromptText("+380XXXXXXXXX");
        addRow(0, "Назва *:", nameField);
        addRow(1, "Розташування:", locationField);
        addRow(2, "Телефон:", phoneField);
        if (source != null) {
            nameField.setText(source.getName());
            locationField.setText(source.getLocation());
            phoneField.setText(source.getPhone());
        }
        setOnShown(e -> nameField.requestFocus());
    }

    @Override
    protected Department collect() {
        Department d = new Department();
        d.setId(source == null ? 0 : source.getId());
        d.setName(nameField.getText());
        d.setLocation(locationField.getText());
        d.setPhone(phoneField.getText());
        return d;
    }

    public TextField getNameField() {
        return nameField;
    }
}
