package ua.sumdu.mudryi.ui;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.stage.Window;
import ua.sumdu.mudryi.exception.ValidationException;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.DepartmentStatistics;

import java.util.List;
import java.util.function.Consumer;

/**
 * Діалог переведення всіх працівників обраного підрозділу до іншого підрозділу.
 * Результат — цільовий підрозділ.
 */
public class TransferDialog extends FormDialog<Department> {

    private final ComboBox<Department> targetBox = new ComboBox<Department>();

    public TransferDialog(Window owner, DepartmentStatistics from, List<Department> departments,
                          Consumer<Department> saver) {
        super(owner, "Переведення всіх працівників підрозділу", saver);
        Label fromLabel = new Label(from.getDepartmentName() + "  (працівників: " + from.getEmployeeCount() + ")");
        fromLabel.getStyleClass().add("bold");
        for (Department d : departments) {
            if (d.getId() != from.getDepartmentId()) {
                targetBox.getItems().add(d);
            }
        }
        targetBox.setPromptText("оберіть підрозділ");
        targetBox.setMaxWidth(Double.MAX_VALUE);
        addRow(0, "З підрозділу:", fromLabel);
        addRow(1, "До підрозділу *:", targetBox);
        Label hint = new Label("Усі працівники вихідного підрозділу будуть переведені однією транзакцією.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        form.add(hint, 0, 2, 2, 1);
    }

    @Override
    protected Department collect() {
        Department target = targetBox.getValue();
        if (target == null) {
            throw new ValidationException("Оберіть підрозділ, до якого потрібно перевести працівників.");
        }
        return target;
    }

    public ComboBox<Department> getTargetBox() {
        return targetBox;
    }
}
