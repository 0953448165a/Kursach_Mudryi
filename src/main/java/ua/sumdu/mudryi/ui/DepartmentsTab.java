package ua.sumdu.mudryi.ui;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.DepartmentStatistics;
import ua.sumdu.mudryi.model.Employee;
import ua.sumdu.mudryi.service.HrService;
import ua.sumdu.mudryi.service.StatisticsCalculator;
import ua.sumdu.mudryi.service.StatisticsCalculator.SortOrder;

import java.util.List;
import java.util.Optional;

/**
 * Вкладка «Підрозділи» (варіант 4):
 * список підрозділів із кількістю працівників, сортування за кількістю,
 * перегляд працівників обраного підрозділу, CRUD підрозділів, переведення всіх працівників.
 */
public class DepartmentsTab extends Tab {

    private final HrService service;
    private final MainView main;

    private final TableView<DepartmentStatistics> departmentTable = new TableView<DepartmentStatistics>();
    private final TableView<Employee> employeeTable = Tables.employeeTable(false);
    private final ComboBox<SortOrder> sortBox = new ComboBox<SortOrder>();
    private final Label employeesHeader = new Label("Оберіть підрозділ, щоб переглянути його працівників");
    private final Button addEmployeeButton = new Button("Додати працівника до підрозділу");
    private final Button transferButton = new Button("Перевести всіх працівників…");

    private List<DepartmentStatistics> statistics;

    public DepartmentsTab(HrService service, MainView main) {
        super("Підрозділи");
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
        add.setOnAction(e -> addDepartment());
        edit.setOnAction(e -> editDepartment());
        delete.setOnAction(e -> deleteDepartment());
        refresh.setOnAction(e -> main.refreshAll());
        transferButton.setOnAction(e -> transferAll());

        sortBox.getItems().setAll(SortOrder.values());
        sortBox.getSelectionModel().select(SortOrder.BY_COUNT_DESC);
        sortBox.setOnAction(e -> applySort());

        ToolBar toolBar = new ToolBar(add, edit, delete, new Separator(Orientation.VERTICAL),
                transferButton, new Separator(Orientation.VERTICAL),
                new Label("Сортування:"), sortBox, new Separator(Orientation.VERTICAL), refresh);

        departmentTable.getColumns().add(Tables.numberColumn("ID", 45, DepartmentStatistics::getDepartmentId));
        departmentTable.getColumns().add(Tables.column("Назва підрозділу", 210, DepartmentStatistics::getDepartmentName));
        departmentTable.getColumns().add(Tables.column("Розташування", 130, DepartmentStatistics::getLocation));
        departmentTable.getColumns().add(Tables.column("Телефон", 115, DepartmentStatistics::getPhone));
        TableColumn<DepartmentStatistics, Integer> count =
                Tables.numberColumn("Працівників", 95, DepartmentStatistics::getEmployeeCount);
        count.getStyleClass().add("count-column");
        departmentTable.getColumns().add(count);
        departmentTable.setPlaceholder(new Label("Підрозділів немає"));
        departmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        departmentTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> showEmployeesOf(selected));
        departmentTable.setRowFactory(tv -> {
            javafx.scene.control.TableRow<DepartmentStatistics> row = new javafx.scene.control.TableRow<DepartmentStatistics>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    editDepartment();
                }
            });
            return row;
        });

        employeesHeader.getStyleClass().add("section-title");
        addEmployeeButton.setDisable(true);
        transferButton.setDisable(true);
        addEmployeeButton.setOnAction(e -> {
            DepartmentStatistics s = departmentTable.getSelectionModel().getSelectedItem();
            if (s != null) {
                main.getEmployeesTab().addEmployee(s.getDepartment());
            }
        });
        VBox right = new VBox(8, employeesHeader, employeeTable, addEmployeeButton);
        right.setPadding(new Insets(8));
        VBox.setVgrow(employeeTable, Priority.ALWAYS);

        VBox left = new VBox(departmentTable);
        left.setPadding(new Insets(8));
        VBox.setVgrow(departmentTable, Priority.ALWAYS);

        SplitPane split = new SplitPane(left, right);
        split.setDividerPositions(0.52);

        BorderPane pane = new BorderPane(split);
        pane.setTop(toolBar);
        setContent(pane);
    }

    public void refresh() {
        DepartmentStatistics selected = departmentTable.getSelectionModel().getSelectedItem();
        int selectedId = selected == null ? -1 : selected.getDepartmentId();
        statistics = service.getDepartmentStatistics();
        applySort();
        if (selectedId > 0) {
            selectById(selectedId);
        }
    }

    private void applySort() {
        if (statistics == null) {
            return;
        }
        DepartmentStatistics selected = departmentTable.getSelectionModel().getSelectedItem();
        departmentTable.getSortOrder().clear();
        departmentTable.getItems().setAll(StatisticsCalculator.sort(statistics, sortBox.getValue()));
        if (selected != null) {
            selectById(selected.getDepartmentId());
        }
    }

    public void selectById(int id) {
        for (DepartmentStatistics s : departmentTable.getItems()) {
            if (s.getDepartmentId() == id) {
                departmentTable.getSelectionModel().select(s);
                departmentTable.scrollTo(s);
                return;
            }
        }
        showEmployeesOf(null);
    }

    private void showEmployeesOf(DepartmentStatistics s) {
        boolean has = s != null;
        addEmployeeButton.setDisable(!has);
        transferButton.setDisable(!has);
        if (!has) {
            employeesHeader.setText("Оберіть підрозділ, щоб переглянути його працівників");
            employeeTable.getItems().clear();
            return;
        }
        try {
            List<Employee> list = service.getEmployeesOfDepartment(s.getDepartmentId());
            employeeTable.getItems().setAll(list);
            employeesHeader.setText("Працівники підрозділу «" + s.getDepartmentName() + "»: " + list.size());
        } catch (RuntimeException ex) {
            Dialogs.error(main.getWindow(), ex);
        }
    }

    private void addDepartment() {
        DepartmentDialog dialog = new DepartmentDialog(main.getWindow(), null, service::saveDepartment);
        Optional<Department> result = dialog.showAndWait();
        if (result.isPresent()) {
            main.refreshAll();
            selectById(result.get().getId());
            main.setStatus("Додано підрозділ «" + result.get().getName() + "».");
        }
    }

    private void editDepartment() {
        DepartmentStatistics s = requireSelection();
        if (s == null) {
            return;
        }
        DepartmentDialog dialog = new DepartmentDialog(main.getWindow(), s.getDepartment(), service::saveDepartment);
        Optional<Department> result = dialog.showAndWait();
        if (result.isPresent()) {
            main.refreshAll();
            main.setStatus("Підрозділ «" + result.get().getName() + "» оновлено.");
        }
    }

    private void deleteDepartment() {
        DepartmentStatistics s = requireSelection();
        if (s == null) {
            return;
        }
        if (!Dialogs.confirm(main.getWindow(), "Видалити підрозділ «" + s.getDepartmentName() + "»?",
                "Операцію неможливо скасувати.")) {
            return;
        }
        try {
            service.deleteDepartment(s.getDepartment());
            main.refreshAll();
            main.setStatus("Підрозділ «" + s.getDepartmentName() + "» видалено.");
        } catch (RuntimeException ex) {
            Dialogs.error(main.getWindow(), ex);
        }
    }

    /** Варіант 4, до 85 балів: переведення всіх працівників підрозділу до іншого. */
    private void transferAll() {
        final DepartmentStatistics from = requireSelection();
        if (from == null) {
            return;
        }
        if (from.getEmployeeCount() == 0) {
            Dialogs.info(main.getWindow(), "Немає кого переводити",
                    "У підрозділі «" + from.getDepartmentName() + "» немає працівників.");
            return;
        }
        final int[] moved = new int[1];
        TransferDialog dialog = new TransferDialog(main.getWindow(), from, service.getDepartments(),
                target -> moved[0] = service.transferAllEmployees(from.getDepartment(), target));
        Optional<Department> result = dialog.showAndWait();
        if (result.isPresent()) {
            main.refreshAll();
            selectById(result.get().getId());
            String msg = "Переведено працівників: " + moved[0] + " — з «" + from.getDepartmentName()
                    + "» до «" + result.get().getName() + "».";
            main.setStatus(msg);
            Dialogs.info(main.getWindow(), "Переведення виконано", msg);
        }
    }

    private DepartmentStatistics requireSelection() {
        DepartmentStatistics s = departmentTable.getSelectionModel().getSelectedItem();
        if (s == null) {
            Dialogs.info(main.getWindow(), "Підрозділ не обрано", "Оберіть підрозділ у таблиці.");
        }
        return s;
    }

    public TableView<DepartmentStatistics> getDepartmentTable() {
        return departmentTable;
    }

    public ComboBox<SortOrder> getSortBox() {
        return sortBox;
    }

    public List<DepartmentStatistics> getStatistics() {
        return statistics;
    }
}
