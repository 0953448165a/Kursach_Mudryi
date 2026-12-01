package ua.sumdu.mudryi.ui;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.util.Duration;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.Employee;
import ua.sumdu.mudryi.service.HrService;

import java.util.List;
import java.util.Optional;

/**
 * Вкладка «Працівники»: перегляд усіх працівників, пошук за прізвищем, додавання, редагування, видалення.
 */
public class EmployeesTab extends Tab {

    private final HrService service;
    private final MainView main;
    private final TableView<Employee> table = Tables.employeeTable(true);
    private final TextField searchField = new TextField();
    private final Label countLabel = new Label();

    public EmployeesTab(HrService service, MainView main) {
        super("Працівники");
        this.service = service;
        this.main = main;
        setClosable(false);
        build();
    }

    private void build() {
        Button add = new Button("Додати");
        add.getStyleClass().add("accent");
        Button edit = new Button("Редагувати");
        Button delete = new Button("Видалити");
        Button refresh = new Button("Оновити");
        add.setOnAction(e -> addEmployee(null));
        edit.setOnAction(e -> editEmployee());
        delete.setOnAction(e -> deleteEmployee());
        refresh.setOnAction(e -> main.refreshAll());

        searchField.setPromptText("Пошук за прізвищем…");
        searchField.setPrefWidth(220);
        PauseTransition debounce = new PauseTransition(Duration.millis(250));
        debounce.setOnFinished(e -> refresh());
        searchField.textProperty().addListener((obs, o, n) -> debounce.playFromStart());

        ToolBar toolBar = new ToolBar(add, edit, delete, new Separator(Orientation.VERTICAL),
                new Label("Пошук:"), searchField, new Separator(Orientation.VERTICAL), refresh,
                new Separator(Orientation.VERTICAL), countLabel);

        table.setRowFactory(tv -> {
            TableRow<Employee> row = new TableRow<Employee>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    editEmployee();
                }
            });
            return row;
        });

        BorderPane pane = new BorderPane(table);
        BorderPane.setMargin(table, new Insets(8));
        pane.setTop(toolBar);
        setContent(pane);
    }

    public void refresh() {
        try {
            List<Employee> list = service.searchEmployeesByLastName(searchField.getText());
            Employee selected = table.getSelectionModel().getSelectedItem();
            table.getItems().setAll(list);
            if (selected != null) {
                selectById(selected.getId());
            }
            countLabel.setText("Знайдено: " + list.size());
        } catch (RuntimeException ex) {
            Dialogs.error(main.getWindow(), ex);
        }
    }

    public void selectById(int id) {
        for (Employee e : table.getItems()) {
            if (e.getId() == id) {
                table.getSelectionModel().select(e);
                table.scrollTo(e);
                return;
            }
        }
    }

    public void addEmployee(Department preselected) {
        try {
            EmployeeDialog dialog = new EmployeeDialog(main.getWindow(), null, service.getDepartments(),
                    preselected, service::saveEmployee);
            Optional<Employee> result = dialog.showAndWait();
            if (result.isPresent()) {
                main.refreshAll();
                selectById(result.get().getId());
                main.setStatus("Додано працівника " + result.get().getFullName() + ".");
            }
        } catch (RuntimeException ex) {
            Dialogs.error(main.getWindow(), ex);
        }
    }

    private void editEmployee() {
        Employee selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(main.getWindow(), "Працівника не обрано", "Оберіть працівника у таблиці.");
            return;
        }
        try {
            EmployeeDialog dialog = new EmployeeDialog(main.getWindow(), selected, service.getDepartments(),
                    null, service::saveEmployee);
            Optional<Employee> result = dialog.showAndWait();
            if (result.isPresent()) {
                main.refreshAll();
                selectById(result.get().getId());
                main.setStatus("Дані працівника " + result.get().getFullName() + " оновлено.");
            }
        } catch (RuntimeException ex) {
            Dialogs.error(main.getWindow(), ex);
        }
    }

    private void deleteEmployee() {
        Employee selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(main.getWindow(), "Працівника не обрано", "Оберіть працівника у таблиці.");
            return;
        }
        if (!Dialogs.confirm(main.getWindow(), "Видалити працівника " + selected.getFullName() + "?",
                "Запис буде остаточно видалено з бази даних.")) {
            return;
        }
        try {
            service.deleteEmployee(selected);
            main.refreshAll();
            main.setStatus("Працівника " + selected.getFullName() + " видалено.");
        } catch (RuntimeException ex) {
            Dialogs.error(main.getWindow(), ex);
        }
    }

    public TableView<Employee> getTable() {
        return table;
    }

    public TextField getSearchField() {
        return searchField;
    }
}
