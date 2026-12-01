package ua.sumdu.mudryi;

/**
 * Точка входу для запуску з «fat jar» (java -jar kursach-mudryi.jar).
 * Окремий клас, що не наслідує Application, потрібен, щоб JavaFX коректно
 * завантажувався з class path без module path.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
