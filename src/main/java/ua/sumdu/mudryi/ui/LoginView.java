package ua.sumdu.mudryi.ui;

import javafx.concurrent.Task;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ua.sumdu.mudryi.db.ConnectionManager;
import ua.sumdu.mudryi.exception.AppException;
import ua.sumdu.mudryi.service.Validator;

import java.util.function.Consumer;

/**
 * Вікно підключення до PostgreSQL: адреса, порт, назва БД, логін і пароль.
 * Перевірка з'єднання виконується у фоновому потоці, щоб інтерфейс не «зависав».
 */
public class LoginView {

    private final VBox root = new VBox(14);
    private final TextField hostField = new TextField("localhost");
    private final TextField portField = new TextField("5432");
    private final TextField databaseField = new TextField("kursach_hr");
    private final TextField userField = new TextField("postgres");
    private final PasswordField passwordField = new PasswordField();
    private final Label errorLabel = new Label();
    private final Button connectButton = new Button("Підключитися");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Consumer<ConnectionManager> onConnected;

    public LoginView(Consumer<ConnectionManager> onConnected) {
        this.onConnected = onConnected;
        build();
    }

    private void build() {
        root.getStyleClass().add("login-root");
        root.setPadding(new Insets(28, 36, 28, 36));
        root.setAlignment(Pos.TOP_CENTER);

        Label title = new Label("Облік підрозділів та працівників");
        title.getStyleClass().add("login-title");
        Label subtitle = new Label("Підключення до бази даних PostgreSQL");
        subtitle.getStyleClass().add("login-subtitle");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setHalignment(HPos.RIGHT);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labels, fields);

        passwordField.setPromptText("пароль користувача БД");
        form.addRow(0, new Label("Сервер:"), hostField);
        form.addRow(1, new Label("Порт:"), portField);
        form.addRow(2, new Label("База даних:"), databaseField);
        form.addRow(3, new Label("Логін:"), userField);
        form.addRow(4, new Label("Пароль:"), passwordField);

        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(Double.MAX_VALUE);
        errorLabel.setVisible(false);
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());

        progress.setPrefSize(22, 22);
        progress.setVisible(false);
        connectButton.setDefaultButton(true);
        connectButton.getStyleClass().add("accent");
        connectButton.setOnAction(e -> connect());
        HBox buttons = new HBox(10, progress, connectButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title, subtitle, form, errorLabel, buttons);
    }

    private void connect() {
        errorLabel.setVisible(false);
        final ConnectionManager manager;
        try {
            int port = Validator.parsePort(portField.getText());
            manager = new ConnectionManager(hostField.getText(), port, databaseField.getText(),
                    userField.getText(), passwordField.getText());
        } catch (AppException ex) {
            showError(ex.getMessage());
            return;
        }

        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() {
                manager.testConnection();
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            setBusy(false);
            onConnected.accept(manager);
        });
        task.setOnFailed(e -> {
            setBusy(false);
            Throwable ex = task.getException();
            showError(ex instanceof AppException ? ex.getMessage() : "Непередбачена помилка: " + ex);
        });
        setBusy(true);
        Thread thread = new Thread(task, "db-connect");
        thread.setDaemon(true);
        thread.start();
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        connectButton.setDisable(busy);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    public Parent getRoot() {
        return root;
    }

    // доступ для автоматизованого формування скріншотів
    public PasswordField getPasswordField() {
        return passwordField;
    }

    public Button getConnectButton() {
        return connectButton;
    }
}
