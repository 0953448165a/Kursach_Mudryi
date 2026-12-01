package ua.sumdu.mudryi.ui;

import javafx.event.ActionEvent;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import ua.sumdu.mudryi.App;
import ua.sumdu.mudryi.exception.AppException;

import java.util.function.Consumer;

/**
 * Базовий діалог-форма. Натискання «Зберегти» збирає об'єкт з полів форми і передає його
 * обробнику збереження. Якщо виникає помилка (валідація або БД) — вона показується
 * всередині діалогу, а введені дані не втрачаються.
 *
 * @param <T> тип об'єкта, що редагується
 */
public abstract class FormDialog<T> extends Dialog<T> {

    public static final ButtonType SAVE = new ButtonType("Зберегти", ButtonBar.ButtonData.OK_DONE);
    public static final ButtonType CANCEL = new ButtonType("Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);

    protected final GridPane form = new GridPane();
    private final Label errorLabel = new Label();
    private T saved;

    protected FormDialog(Window owner, String title, Consumer<T> saver) {
        if (owner != null) {
            initOwner(owner);
        }
        setTitle(title);
        setHeaderText(title);
        getDialogPane().getStylesheets().add(App.class.getResource(App.STYLESHEET).toExternalForm());
        getDialogPane().getButtonTypes().addAll(SAVE, CANCEL);

        form.setHgap(10);
        form.setVgap(9);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHalignment(HPos.RIGHT);
        c1.setMinWidth(130);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        c2.setPrefWidth(300);
        form.getColumnConstraints().addAll(c1, c2);

        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(440);
        errorLabel.setVisible(false);
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());

        VBox content = new VBox(12, form, errorLabel);
        content.setPadding(new Insets(10, 4, 0, 4));
        getDialogPane().setContent(content);

        Button saveButton = (Button) getDialogPane().lookupButton(SAVE);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                T value = collect();
                saver.accept(value);
                saved = value;
            } catch (AppException ex) {
                showError(ex.getMessage());
                event.consume(); // не закривати діалог
            }
        });
        setResultConverter(button -> button == SAVE ? saved : null);
    }

    protected void addRow(int row, String label, Node field) {
        form.addRow(row, new Label(label), field);
    }

    public void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        getDialogPane().getScene().getWindow().sizeToScene();
    }

    /** Будує об'єкт із полів форми. Може кидати ValidationException для помилок формату. */
    protected abstract T collect();

    /** Програмно натиснути «Зберегти» (для автоматизованого формування скріншотів). */
    public void pressSave() {
        ((Button) getDialogPane().lookupButton(SAVE)).fire();
    }
}
