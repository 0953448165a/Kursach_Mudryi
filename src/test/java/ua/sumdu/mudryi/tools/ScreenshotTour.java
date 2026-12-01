package ua.sumdu.mudryi.tools;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;
import ua.sumdu.mudryi.App;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.DepartmentStatistics;
import ua.sumdu.mudryi.model.Employee;
import ua.sumdu.mudryi.service.StatisticsCalculator.SortOrder;
import ua.sumdu.mudryi.ui.MainView;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Допоміжна утиліта (не входить у застосунок): запускає реальний застосунок, проходить
 * основними сценаріями та зберігає знімки вікон у docs/screenshots для пояснювальної записки.
 * <p>
 * Запуск: java ... ua.sumdu.mudryi.tools.ScreenshotTour &lt;port&gt; &lt;password&gt; &lt;outDir&gt;
 */
public class ScreenshotTour {

    private static final long STEP = 900;

    private static String port;
    private static String password;
    private static File outDir;
    private static App app;

    public static void main(String[] args) {
        port = args[0];
        password = args[1];
        outDir = new File(args[2]);
        outDir.mkdirs();
        Application.launch(TourApp.class, args);
    }

    /** Застосунок, який після старту запускає сценарій у фоновому потоці. */
    public static class TourApp extends App {
        @Override
        public void start(Stage primaryStage) {
            super.start(primaryStage);
            app = this;
            Thread t = new Thread(() -> {
                try {
                    runTour();
                } catch (Throwable e) {
                    e.printStackTrace();
                } finally {
                    Platform.exit();
                }
            }, "tour");
            t.setDaemon(true);
            t.start();
        }
    }

    // ------------------------------------------------------------------ сценарій

    private static void runTour() throws Exception {
        sleep(1500);
        Stage stage = app.getStage();

        // 1. Вікно входу
        fx(() -> {
            TextField portField = (TextField) lookupAll(stage.getScene().getRoot(), ".text-field").get(1);
            portField.setText(port);
            PasswordField pw = (PasswordField) stage.getScene().getRoot().lookup(".password-field");
            pw.setText("wrong-password");
        });
        sleep(STEP);
        shot(stage, "01_login");

        // 2. Помилка входу (неправильний пароль)
        fx(() -> button(stage.getScene().getRoot(), "Підключитися").fire());
        sleep(2500);
        shot(stage, "02_login_error");

        // 3. Успішний вхід
        fx(() -> {
            PasswordField pw = (PasswordField) stage.getScene().getRoot().lookup(".password-field");
            pw.setText(password);
            button(stage.getScene().getRoot(), "Підключитися").fire();
        });
        sleep(3000);
        MainView main = fxGet(() -> findMainView(stage));
        fx(() -> stage.setMaximized(false));
        fx(() -> {
            stage.setWidth(1280);
            stage.setHeight(760);
            stage.centerOnScreen();
        });
        sleep(STEP);
        fx(() -> selectDepartment(main, "Відділ розробки ПЗ"));
        sleep(STEP);
        shot(stage, "03_departments_by_count");

        // 4. Сортування за зростанням
        fx(() -> main.getDepartmentsTab().getSortBox().getSelectionModel().select(SortOrder.BY_COUNT_ASC));
        fx(() -> selectDepartment(main, "Бухгалтерія"));
        sleep(STEP);
        shot(stage, "04_departments_sort_asc");
        fx(() -> main.getDepartmentsTab().getSortBox().getSelectionModel().select(SortOrder.BY_COUNT_DESC));

        // 5. Список працівників
        fx(() -> main.getTabPane().getSelectionModel().select(main.getEmployeesTab()));
        sleep(STEP);
        shot(stage, "05_employees");

        // 6. Пошук за прізвищем
        fx(() -> main.getEmployeesTab().getSearchField().setText("енко"));
        sleep(1200);
        shot(stage, "06_search");
        fx(() -> main.getEmployeesTab().getSearchField().setText(""));
        sleep(800);

        // 7. Додавання працівника
        fxAsync(() -> button(main.getRoot(), "Додати", main.getEmployeesTab().getContent()).fire());
        sleep(STEP);
        Window dlg = topDialog(stage);
        fx(() -> {
            fillEmployee(dlg, "Мудрий", "Ярослав", "Валерійович", "Java-розробник", "01.09.2025", "38500,00",
                    "mudryi@company.ua");
            selectCombo(dlg, "Відділ розробки ПЗ");
        });
        sleep(STEP);
        shot(dlg, "07_add_employee");
        fx(() -> pressSave(dlg));
        sleep(1200);
        fx(() -> selectEmployee(main, "Мудрий"));
        sleep(STEP);
        shot(stage, "08_employee_added");

        // 8. Перевірка введених даних
        fxAsync(() -> button(main.getRoot(), "Додати", main.getEmployeesTab().getContent()).fire());
        sleep(STEP);
        Window bad = topDialog(stage);
        fx(() -> {
            fillEmployee(bad, "К", "Ivan2", "", "", "15.03.2030", "-100", "ivan@");
            pressSave(bad);
        });
        sleep(1200);
        shot(bad, "09_validation_errors");
        fx(() -> pressCancel(bad));
        sleep(STEP);

        // 9. Редагування працівника
        fx(() -> selectEmployee(main, "Мудрий"));
        fxAsync(() -> button(main.getRoot(), "Редагувати", main.getEmployeesTab().getContent()).fire());
        sleep(STEP);
        Window edit = topDialog(stage);
        fx(() -> {
            List<Node> fields = lookupAll(edit.getScene().getRoot(), ".text-field");
            ((TextField) fields.get(3)).setText("Senior Java-розробник");
            ((TextField) fields.get(5)).setText("52000");
        });
        sleep(STEP);
        shot(edit, "10_edit_employee");
        fx(() -> pressSave(edit));
        sleep(1200);

        // 10. Видалення працівника (підтвердження)
        fx(() -> selectEmployee(main, "Мудрий"));
        fxAsync(() -> button(main.getRoot(), "Видалити", main.getEmployeesTab().getContent()).fire());
        sleep(STEP);
        Window confirm = topDialog(stage);
        shot(confirm, "11_delete_confirm");
        fx(() -> pressButton(confirm, ButtonType.YES));
        sleep(1200);

        // 11. Додавання підрозділу
        fx(() -> main.getTabPane().getSelectionModel().select(main.getDepartmentsTab()));
        sleep(500);
        fxAsync(() -> button(main.getRoot(), "Додати", main.getDepartmentsTab().getContent()).fire());
        sleep(STEP);
        Window depDlg = topDialog(stage);
        fx(() -> {
            List<Node> fields = lookupAll(depDlg.getScene().getRoot(), ".text-field");
            ((TextField) fields.get(0)).setText("Відділ продажів");
            ((TextField) fields.get(1)).setText("Корпус В, к. 305");
            ((TextField) fields.get(2)).setText("+380542123407");
        });
        sleep(STEP);
        shot(depDlg, "12_add_department");
        fx(() -> pressSave(depDlg));
        sleep(1500);
        closeAlertIfAny(stage);

        // 12. Спроба видалити підрозділ із працівниками
        fx(() -> selectDepartment(main, "Відділ маркетингу"));
        fxAsync(() -> button(main.getRoot(), "Видалити", main.getDepartmentsTab().getContent()).fire());
        sleep(STEP);
        Window c2 = topDialog(stage);
        fxAsync(() -> pressButton(c2, ButtonType.YES));
        sleep(1200);
        Window err = topDialog(stage);
        shot(err, "13_delete_department_error");
        fx(() -> pressButton(err, ButtonType.OK));
        sleep(STEP);

        // 13. Переведення всіх працівників підрозділу
        fx(() -> selectDepartment(main, "Юридичний відділ"));
        sleep(STEP);
        shot(stage, "14_before_transfer");
        fxAsync(() -> button(main.getRoot(), "Перевести всіх працівників…", main.getDepartmentsTab().getContent()).fire());
        sleep(STEP);
        Window tr = topDialog(stage);
        fx(() -> selectCombo(tr, "Відділ продажів"));
        sleep(STEP);
        shot(tr, "15_transfer_dialog");
        fxAsync(() -> pressSave(tr));
        sleep(1500);
        Window trDone = topDialog(stage);
        shot(stage, "16_transfer_done");
        fx(() -> pressButton(trDone, ButtonType.OK));
        sleep(STEP);
        shot(stage, "17_after_transfer");

        // 14. Фонд заробітної плати
        fx(() -> main.getTabPane().getSelectionModel().select(main.getSalaryFundTab()));
        sleep(1500);
        shot(stage, "18_salary_fund");

        // 15. Експорт у JSON
        Path exportFile = outDir.toPath().getParent().resolve("examples").resolve("export_example.json");
        Files.createDirectories(exportFile.getParent());
        fxAsync(() -> main.exportJson(exportFile));
        sleep(1500);
        Window exp = topDialog(stage);
        shot(stage, "19_export_done");
        fx(() -> pressButton(exp, ButtonType.OK));
        sleep(STEP);

        // 16. Імпорт з JSON
        Path importFile = exportFile.getParent().resolve("import_example.json");
        fxAsync(() -> main.importJson(importFile));
        sleep(2000);
        Window imp = topDialog(stage);
        shot(stage, "20_import_done");
        fx(() -> pressButton(imp, ButtonType.OK));
        sleep(STEP);
        fx(() -> main.getTabPane().getSelectionModel().select(main.getDepartmentsTab()));
        fx(() -> selectDepartment(main, "Відділ логістики"));
        sleep(1200);
        shot(stage, "21_after_import");

        // 17. Імпорт некоректного файла
        Path badFile = exportFile.getParent().resolve("import_invalid_example.json");
        fxAsync(() -> main.importJson(badFile));
        sleep(1500);
        Window impErr = topDialog(stage);
        shot(impErr, "22_import_validation_error");
        fx(() -> pressButton(impErr, ButtonType.OK));
        sleep(STEP);
    }

    // ------------------------------------------------------------------ допоміжні

    private static MainView findMainView(Stage stage) {
        // MainView не є вузлом; отримуємо його через властивість root.userData
        Object data = stage.getScene().getRoot().getUserData();
        return (MainView) data;
    }

    private static void selectDepartment(MainView main, String name) {
        TableView<DepartmentStatistics> t = main.getDepartmentsTab().getDepartmentTable();
        for (DepartmentStatistics s : t.getItems()) {
            if (s.getDepartmentName().equals(name)) {
                t.getSelectionModel().select(s);
                t.scrollTo(s);
            }
        }
    }

    private static void selectEmployee(MainView main, String lastName) {
        TableView<Employee> t = main.getEmployeesTab().getTable();
        for (Employee e : t.getItems()) {
            if (e.getLastName().equals(lastName)) {
                t.getSelectionModel().select(e);
                t.scrollTo(e);
            }
        }
    }

    private static void fillEmployee(Window dlg, String last, String first, String middle, String pos,
                                     String date, String salary, String email) {
        List<Node> f = lookupAll(dlg.getScene().getRoot(), ".text-field");
        ((TextField) f.get(0)).setText(last);
        ((TextField) f.get(1)).setText(first);
        ((TextField) f.get(2)).setText(middle);
        ((TextField) f.get(3)).setText(pos);
        ((TextField) f.get(4)).setText(date);
        ((TextField) f.get(5)).setText(salary);
        ((TextField) f.get(6)).setText(email);
    }

    @SuppressWarnings("unchecked")
    private static void selectCombo(Window dlg, String name) {
        ComboBox<Department> box = (ComboBox<Department>) dlg.getScene().getRoot().lookup(".combo-box");
        for (Department d : box.getItems()) {
            if (d.getName().equals(name)) {
                box.getSelectionModel().select(d);
            }
        }
    }

    private static void pressSave(Window dlg) {
        DialogPane pane = (DialogPane) dlg.getScene().getRoot();
        for (ButtonType bt : pane.getButtonTypes()) {
            if (bt.getButtonData() == javafx.scene.control.ButtonBar.ButtonData.OK_DONE) {
                ((Button) pane.lookupButton(bt)).fire();
                return;
            }
        }
    }

    private static void pressCancel(Window dlg) {
        DialogPane pane = (DialogPane) dlg.getScene().getRoot();
        for (ButtonType bt : pane.getButtonTypes()) {
            if (bt.getButtonData() == javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE) {
                ((Button) pane.lookupButton(bt)).fire();
                return;
            }
        }
    }

    private static void pressButton(Window dlg, ButtonType type) {
        DialogPane pane = (DialogPane) dlg.getScene().getRoot();
        ((Button) pane.lookupButton(type)).fire();
    }

    private static void closeAlertIfAny(Stage stage) throws Exception {
        Window w = fxGet(() -> {
            for (Window win : Window.getWindows()) {
                if (win != stage && win.isShowing()) {
                    return win;
                }
            }
            return null;
        });
        if (w != null) {
            fx(() -> pressButton(w, ButtonType.OK));
            sleep(500);
        }
    }

    private static Window topDialog(Stage stage) throws Exception {
        return fxGet(() -> {
            Window found = null;
            for (Window win : Window.getWindows()) {
                if (win != stage && win.isShowing() && win.getScene().getRoot() instanceof DialogPane) {
                    found = win;
                }
            }
            if (found == null) {
                throw new IllegalStateException("Діалог не знайдено");
            }
            return found;
        });
    }

    private static Button button(Node root, String text) {
        return button(root, text, root);
    }

    private static Button button(Node root, String text, Node scope) {
        for (Node n : lookupAll(scope, ".button")) {
            if (n instanceof Button && text.equals(((Button) n).getText())) {
                return (Button) n;
            }
        }
        throw new IllegalStateException("Кнопку не знайдено: " + text);
    }

    private static List<Node> lookupAll(Node root, String selector) {
        Set<Node> set = root.lookupAll(selector);
        return new ArrayList<Node>(set);
    }

    private static void shot(Window window, String name) throws Exception {
        fx(() -> {
            try {
                Robot robot = new Robot();
                // невидима рамка вікна Windows 10/11 (~7 px з боків і знизу)
                double border = 7;
                Rectangle2D r = new Rectangle2D(window.getX() + border, window.getY(),
                        window.getWidth() - 2 * border, window.getHeight() - border);
                WritableImage img = robot.getScreenCapture(null, r, false);
                ImageIO.write(toBuffered(img), "png", new File(outDir, name + ".png"));
                System.out.println("saved " + name);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static BufferedImage toBuffered(WritableImage img) {
        int w = (int) img.getWidth();
        int h = (int) img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader pr = img.getPixelReader();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(x, y, pr.getArgb(x, y));
            }
        }
        return out;
    }

    private static void fx(Runnable r) throws Exception {
        fxGet(() -> {
            r.run();
            return null;
        });
    }

    private static void fxAsync(Runnable r) {
        Platform.runLater(r);
    }

    private static <T> T fxGet(Callable<T> c) throws Exception {
        AtomicReference<T> result = new AtomicReference<T>();
        AtomicReference<Exception> error = new AtomicReference<Exception>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(c.call());
            } catch (Exception e) {
                error.set(e);
            } finally {
                latch.countDown();
            }
        });
        latch.await();
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private static void sleep(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }
}
