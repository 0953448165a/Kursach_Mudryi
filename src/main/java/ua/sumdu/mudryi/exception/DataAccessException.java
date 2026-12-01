package ua.sumdu.mudryi.exception;

import java.sql.SQLException;

/**
 * Помилка під час роботи з базою даних. Перетворює SQLException на зрозуміле користувачу повідомлення
 * на основі коду SQLSTATE (https://www.postgresql.org/docs/current/errcodes-appendix.html).
 */
public class DataAccessException extends AppException {

    private final String sqlState;

    public DataAccessException(String message, SQLException cause) {
        super(message + describe(cause), cause);
        this.sqlState = cause == null ? null : cause.getSQLState();
    }

    public DataAccessException(String message) {
        super(message);
        this.sqlState = null;
    }

    public String getSqlState() {
        return sqlState;
    }

    private static String describe(SQLException e) {
        if (e == null) {
            return "";
        }
        String state = e.getSQLState();
        if (state == null) {
            return "\n" + e.getMessage();
        }
        if ("28P01".equals(state) || "28000".equals(state)) {
            return "\nНеправильний логін або пароль користувача бази даних.";
        }
        if ("3D000".equals(state)) {
            return "\nБазу даних із вказаною назвою не знайдено.";
        }
        if (state.startsWith("08")) {
            return "\nНе вдалося з'єднатися із сервером PostgreSQL. Перевірте хост, порт та чи запущено сервер.";
        }
        if ("23505".equals(state)) {
            return "\nЗапис із такими унікальними даними (назва підрозділу або e-mail) уже існує.";
        }
        if ("23503".equals(state)) {
            return "\nПорушено зв'язок між таблицями: на запис посилаються інші записи або вказано неіснуючий підрозділ.";
        }
        if ("23514".equals(state)) {
            return "\nДані не пройшли перевірку обмежень таблиці (наприклад, зарплата має бути більшою за 0).";
        }
        if ("42P01".equals(state)) {
            return "\nУ базі даних відсутні потрібні таблиці. Виконайте скрипт sql/init.sql.";
        }
        return "\n" + e.getMessage();
    }
}
