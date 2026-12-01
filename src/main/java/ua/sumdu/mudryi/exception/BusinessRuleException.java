package ua.sumdu.mudryi.exception;

/**
 * Операцію заборонено правилами предметної області
 * (наприклад, видалення підрозділу, у якому ще є працівники).
 */
public class BusinessRuleException extends AppException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
