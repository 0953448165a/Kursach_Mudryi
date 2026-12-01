package ua.sumdu.mudryi.db;

import ua.sumdu.mudryi.exception.DataAccessException;
import ua.sumdu.mudryi.exception.ValidationException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Зберігає параметри підключення до PostgreSQL (хост, порт, БД, логін, пароль)
 * та видає нові JDBC-з'єднання. Пароль зберігається лише в пам'яті на час роботи програми.
 */
public class ConnectionManager {

    private static final int CONNECT_TIMEOUT_SECONDS = 5;

    private final String url;
    private final String user;
    private final String password;

    public ConnectionManager(String host, int port, String database, String user, String password) {
        if (host == null || host.isBlank()) {
            throw new ValidationException("Вкажіть адресу сервера БД.");
        }
        if (port < 1 || port > 65535) {
            throw new ValidationException("Порт має бути числом від 1 до 65535.");
        }
        if (database == null || database.isBlank()) {
            throw new ValidationException("Вкажіть назву бази даних.");
        }
        if (user == null || user.isBlank()) {
            throw new ValidationException("Вкажіть логін користувача БД.");
        }
        this.url = "jdbc:postgresql://" + host.trim() + ":" + port + "/" + database.trim();
        this.user = user.trim();
        this.password = password == null ? "" : password;
    }

    /** Відкриває нове з'єднання. Викликач відповідає за його закриття (try-with-resources). */
    public Connection getConnection() {
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", password);
        props.setProperty("connectTimeout", String.valueOf(CONNECT_TIMEOUT_SECONDS));
        props.setProperty("ApplicationName", "Kursach_Mudryi HR");
        try {
            return DriverManager.getConnection(url, props);
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося підключитися до бази даних.", e);
        }
    }

    /** Перевіряє, що з'єднання встановлюється, а потрібні таблиці існують. */
    public void testConnection() {
        try (Connection connection = getConnection()) {
            try (java.sql.Statement st = connection.createStatement()) {
                st.executeQuery("SELECT 1 FROM departments LIMIT 1").close();
                st.executeQuery("SELECT 1 FROM employees LIMIT 1").close();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Підключення встановлено, але структура БД некоректна.", e);
        }
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }
}
