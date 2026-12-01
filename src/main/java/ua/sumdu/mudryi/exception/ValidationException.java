package ua.sumdu.mudryi.exception;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Некоректні дані, введені користувачем або прочитані з файла.
 * Містить перелік усіх виявлених помилок, щоб показати їх користувачу одним повідомленням.
 */
public class ValidationException extends AppException {

    private final List<String> errors;

    public ValidationException(List<String> errors) {
        super(join(errors));
        this.errors = new ArrayList<String>(errors);
    }

    public ValidationException(String error) {
        this(Collections.singletonList(error));
    }

    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    private static String join(List<String> errors) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < errors.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append("• ").append(errors.get(i));
        }
        return sb.toString();
    }
}
