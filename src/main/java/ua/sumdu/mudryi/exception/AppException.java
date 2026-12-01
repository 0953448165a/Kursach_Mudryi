package ua.sumdu.mudryi.exception;

/**
 * Базовий виняток застосунку. Повідомлення винятку призначене для показу користувачу.
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
