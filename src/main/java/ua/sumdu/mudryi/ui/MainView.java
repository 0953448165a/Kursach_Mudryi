package ua.sumdu.mudryi.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import ua.sumdu.mudryi.db.ConnectionManager;
import ua.sumdu.mudryi.model.ImportResult;
import ua.sumdu.mudryi.service.HrService;
import ua.sumdu.mudryi.service.JsonExchangeService;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Головне вікно: меню (експорт/імпорт JSON, зміна підключення, довідка), вкладки та рядок стану.
 */
public class MainView {

    private final Stage stage;
    private final ConnectionManager connectionManager;
    private final HrService service;
    private final JsonExchangeService exchangeService;
    private final Runnable onLogout;

    private final BorderPane root = new BorderPane();
    private final TabPane tabPane = new TabPane();
    private final Label statusLabel = new Label();
    private final DepartmentsTab departmentsTab;
    private final EmployeesTab employeesTab;
    private final SalaryFundTab salaryFundTab;

    public MainView(Stage stage, ConnectionManager connectionManager, Runnable onLogout) {
        this.stage = stage;
        this.connectionManager = connectionManager;
        this.service = new HrService(connectionManager);
        this.exchangeService = new JsonExchangeService(connectionManager);
        this.onLogout = onLogout;
        this.departmentsTab = new DepartmentsTab(service, this);
        this.employeesTab = new EmployeesTab(service, this);
        this.salaryFundTab = new SalaryFundTab(service, this);
        build();
        refreshAll();
        setStatus("Підключено: " + connectionManager.getUser() + " @ " + connectionManager.getUrl());
    }

    private void build() {
        root.setUserData(this);
        root.setTop(buildMenu());
        tabPane.getTabs().addAll(departmentsTab, employeesTab, salaryFundTab);
        root.setCenter(tabPane);

        Label user = new Label("Користувач БД: " + connectionManager.getUser());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox status = new HBox(10, statusLabel, spacer, user);
        status.getStyleClass().add("status-bar");
        status.setPadding(new Insets(4, 10, 4, 10));
        root.setBottom(status);
    }

    private MenuBar buildMenu() {
        MenuItem export = new MenuItem("Експорт у JSON…");
        export.setAccelerator(KeyCombination.keyCombination("Ctrl+E"));
        export.setOnAction(e -> exportJson());
        MenuItem importItem = new MenuItem("Імпорт з JSON…");
        importItem.setAccelerator(KeyCombination.keyCombination("Ctrl+I"));
        importItem.setOnAction(e -> importJson());
        MenuItem refresh = new MenuItem("Оновити дані");
        refresh.setAccelerator(KeyCombination.keyCombination("F5"));
        refresh.setOnAction(e -> refreshAll());
        MenuItem logout = new MenuItem("Змінити підключення…");
        logout.setOnAction(e -> onLogout.run());
        MenuItem exit = new MenuItem("Вихід");
        exit.setOnAction(e -> Platform.exit());
        Menu file = new Menu("Файл", null, export, importItem, new SeparatorMenuItem(), refresh,
                new SeparatorMenuItem(), logout, exit);

        MenuItem about = new MenuItem("Про програму");
        about.setOnAction(e -> Dialogs.info(getWindow(), "Облік підрозділів та працівників",
                "Курсова робота з дисципліни «ООП на мові Java», варіант 4.\n"
                        + "Виконав: Мудрий Ярослав Валерійович, група ІН-43-5.\n"
                        + "Технології: Java 21, JavaFX, JDBC, PostgreSQL, Gson."));
        Menu help = new Menu("Довідка", null, about);
        return new MenuBar(file, help);
    }

    /** Перечитує дані на всіх вкладках після будь-якої зміни в БД. */
    public void refreshAll() {
        try {
            departmentsTab.refresh();
            employeesTab.refresh();
            salaryFundTab.refresh();
        } catch (RuntimeException ex) {
            Dialogs.error(getWindow(), ex);
        }
    }

    // ------------------------------------------------------------- варіант 4, до 100 балів

    private void exportJson() {
        FileChooser chooser = jsonChooser("Експорт даних у JSON");
        chooser.setInitialFileName("hr_export_" + LocalDate.now() + ".json");
        File file = chooser.showSaveDialog(stage);
        if (file != null) {
            exportJson(file.toPath());
        }
    }

    public void exportJson(Path path) {
        try {
            int[] counts = exchangeService.exportToFile(path);
            String msg = "Експортовано підрозділів: " + counts[0] + ", працівників: " + counts[1]
                    + "\nФайл: " + path.toAbsolutePath();
            setStatus("Експорт виконано: " + path.getFileName());
            Dialogs.info(getWindow(), "Експорт виконано", msg);
        } catch (RuntimeException ex) {
            Dialogs.error(getWindow(), ex);
        }
    }

    private void importJson() {
        File file = jsonChooser("Імпорт даних з JSON").showOpenDialog(stage);
        if (file != null) {
            importJson(file.toPath());
        }
    }

    public void importJson(Path path) {
        try {
            ImportResult result = exchangeService.importFromFile(path);
            refreshAll();
            setStatus("Імпорт виконано: " + path.getFileName());
            Dialogs.info(getWindow(), "Імпорт виконано", result.toString());
        } catch (RuntimeException ex) {
            Dialogs.error(getWindow(), ex);
        }
    }

    private FileChooser jsonChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON-файли (*.json)", "*.json"));
        chooser.setInitialDirectory(new File(System.getProperty("user.dir")));
        return chooser;
    }

    public void setStatus(String text) {
        statusLabel.setText(text);
    }

    public Window getWindow() {
        return stage;
    }

    public Parent getRoot() {
        return root;
    }

    public TabPane getTabPane() {
        return tabPane;
    }

    public DepartmentsTab getDepartmentsTab() {
        return departmentsTab;
    }

    public EmployeesTab getEmployeesTab() {
        return employeesTab;
    }

    public SalaryFundTab getSalaryFundTab() {
        return salaryFundTab;
    }

    public HrService getService() {
        return service;
    }
}
