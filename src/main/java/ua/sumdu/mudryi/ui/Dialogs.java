package ua.sumdu.mudryi.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Window;
import ua.sumdu.mudryi.exception.AppException;
import ua.sumdu.mudryi.exception.BusinessRuleException;
import ua.sumdu.mudryi.exception.DataAccessException;
import ua.sumdu.mudryi.exception.ValidationException;

import java.util.Optional;

/**
 * Стандартні повідомлення користувачу: помилки, інформація, підтвердження.
 */
public final class Dialogs {

    private Dialogs() {
    }

    public static void error(Window owner, Throwable ex) {
        String header;
        if (ex instanceof ValidationException) {
            header = "Некоректні дані";
        } else if (ex instanceof BusinessRuleException) {
            header = "Операцію неможливо виконати";
        } else if (ex instanceof DataAccessException) {
            header = "Помилка бази даних";
        } else if (ex instanceof AppException) {
            header = "Помилка";
        } else {
            header = "Непередбачена помилка";
        }
        String text = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        show(owner, Alert.AlertType.ERROR, "Помилка", header, text);
    }

    public static void info(Window owner, String header, String text) {
        show(owner, Alert.AlertType.INFORMATION, "Інформація", header, text);
    }

    public static boolean confirm(Window owner, String header, String text) {
        Alert alert = create(owner, Alert.AlertType.CONFIRMATION, "Підтвердження", header, text);
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.YES;
    }

    public static Alert create(Window owner, Alert.AlertType type, String title, String header, String text) {
        Alert alert = new Alert(type);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        Label content = new Label(text);
        content.setWrapText(true);
        content.setMaxWidth(480);
        alert.getDialogPane().setContent(content);
        return alert;
    }

    private static void show(Window owner, Alert.AlertType type, String title, String header, String text) {
        create(owner, type, title, header, text).showAndWait();
    }
}
