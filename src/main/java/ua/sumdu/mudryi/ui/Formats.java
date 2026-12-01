package ua.sumdu.mudryi.ui;

import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.util.Callback;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Форматування грошових сум, відсотків і дат для відображення в таблицях.
 */
public final class Formats {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private Formats() {
    }

    private static DecimalFormat moneyFormat() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("uk-UA"));
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.00", symbols);
    }

    public static String money(BigDecimal value) {
        return value == null ? "" : moneyFormat().format(value);
    }

    public static String percent(double value) {
        return String.format(Locale.forLanguageTag("uk-UA"), "%.2f %%", value);
    }

    public static String date(LocalDate value) {
        return value == null ? "" : DATE.format(value);
    }

    public static <S> Callback<TableColumn<S, BigDecimal>, TableCell<S, BigDecimal>> moneyCell() {
        return column -> new TableCell<S, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : money(item));
                setAlignment(Pos.CENTER_RIGHT);
            }
        };
    }

    public static <S> Callback<TableColumn<S, LocalDate>, TableCell<S, LocalDate>> dateCell() {
        return column -> new TableCell<S, LocalDate>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : date(item));
                setAlignment(Pos.CENTER);
            }
        };
    }

    public static <S> Callback<TableColumn<S, Double>, TableCell<S, Double>> percentCell() {
        return column -> new TableCell<S, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : percent(item));
                setAlignment(Pos.CENTER_RIGHT);
            }
        };
    }
}
