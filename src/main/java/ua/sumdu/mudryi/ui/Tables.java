package ua.sumdu.mudryi.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import ua.sumdu.mudryi.model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Function;

/**
 * Допоміжні методи побудови колонок таблиць.
 */
public final class Tables {

    private Tables() {
    }

    public static <S, T> TableColumn<S, T> column(String title, double width, Function<S, T> getter) {
        TableColumn<S, T> col = new TableColumn<S, T>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(data -> new ReadOnlyObjectWrapper<T>(getter.apply(data.getValue())));
        return col;
    }

    public static <S> TableColumn<S, Integer> numberColumn(String title, double width, Function<S, Integer> getter) {
        TableColumn<S, Integer> col = column(title, width, getter);
        col.setCellFactory(c -> new TableCell<S, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.valueOf(item));
                setAlignment(Pos.CENTER);
            }
        });
        return col;
    }

    /** Таблиця працівників (використовується на кількох вкладках). */
    public static TableView<Employee> employeeTable(boolean withDepartment) {
        TableView<Employee> table = new TableView<Employee>();
        table.getColumns().add(numberColumn("ID", 50, Employee::getId));
        table.getColumns().add(column("ПІБ", 250, Employee::getFullName));
        table.getColumns().add(column("Посада", 190, Employee::getPosition));
        TableColumn<Employee, LocalDate> hire = column("Дата прийняття", 115, Employee::getHireDate);
        hire.setCellFactory(Formats.<Employee>dateCell());
        table.getColumns().add(hire);
        TableColumn<Employee, BigDecimal> salary = column("Зарплата, грн", 115, Employee::getSalary);
        salary.setCellFactory(Formats.<Employee>moneyCell());
        table.getColumns().add(salary);
        if (withDepartment) {
            table.getColumns().add(column("Підрозділ", 200, Employee::getDepartmentName));
            table.getColumns().add(column("E-mail", 190, Employee::getEmail));
        }
        table.setPlaceholder(new Label("Немає працівників"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return table;
    }
}
