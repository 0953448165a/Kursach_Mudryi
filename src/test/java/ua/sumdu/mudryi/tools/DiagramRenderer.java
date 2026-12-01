package ua.sumdu.mudryi.tools;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Допоміжна утиліта (не входить у застосунок): малює ER-діаграму БД та UML-діаграму класів
 * засобами Java2D і зберігає їх у PNG для пояснювальної записки.
 * Запуск: java ... ua.sumdu.mudryi.tools.DiagramRenderer &lt;outDir&gt;
 */
public class DiagramRenderer {

    private static final Font TITLE = new Font("Arial", Font.BOLD, 26);
    private static final Font NAME = new Font("Arial", Font.BOLD, 15);
    private static final Font STEREO = new Font("Arial", Font.ITALIC, 12);
    private static final Font TEXT = new Font("Consolas", Font.PLAIN, 13);
    private static final Font PKG = new Font("Arial", Font.BOLD, 15);
    private static final Font LABEL = new Font("Arial", Font.PLAIN, 12);

    private static final Color BORDER = new Color(0x2F6FB5);
    private static final Color HEADER = new Color(0xDCE8F6);
    private static final Color BODY = new Color(0xF8FAFD);
    private static final Color LINE = new Color(0x3A4A5E);
    private static final Color PKG_BG = new Color(0xF2F4F7);
    private static final Color PKG_BORDER = new Color(0x9AA8BA);

    private static final int LINE_H = 18;
    private static final int PAD = 8;

    enum EdgeType { ASSOCIATION, DEPENDENCY, INHERITANCE, COMPOSITION, AGGREGATION }

    static class Box {
        final String name;
        final String stereotype;
        final List<String> attrs;
        final List<String> methods;
        double x;
        double y;
        double w;
        double h;

        Box(String name, String stereotype, List<String> attrs, List<String> methods) {
            this.name = name;
            this.stereotype = stereotype;
            this.attrs = attrs;
            this.methods = methods;
        }

        double headerH() {
            return stereotype == null ? 30 : 44;
        }

        void measure(Graphics2D g) {
            double max = g.getFontMetrics(NAME).stringWidth(name);
            if (stereotype != null) {
                max = Math.max(max, g.getFontMetrics(STEREO).stringWidth("«" + stereotype + "»"));
            }
            FontMetrics fm = g.getFontMetrics(TEXT);
            for (String s : attrs) {
                max = Math.max(max, fm.stringWidth(s));
            }
            for (String s : methods) {
                max = Math.max(max, fm.stringWidth(s));
            }
            w = Math.max(150, max + 2 * PAD + 6);
            h = headerH() + sectionH(attrs) + sectionH(methods);
        }

        double sectionH(List<String> lines) {
            return lines.isEmpty() ? 10 : lines.size() * LINE_H + 10;
        }

        Point2D.Double center() {
            return new Point2D.Double(x + w / 2, y + h / 2);
        }
    }

    static class Edge {
        final Box from;
        final Box to;
        final EdgeType type;
        final String label;

        Edge(Box from, Box to, EdgeType type, String label) {
            this.from = from;
            this.to = to;
            this.type = type;
            this.label = label;
        }
    }

    static class Pkg {
        final String name;
        final List<Box> boxes;

        Pkg(String name, Box... boxes) {
            this.name = name;
            this.boxes = Arrays.asList(boxes);
        }
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "docs/diagrams");
        out.mkdirs();
        renderEr(new File(out, "er_diagram.png"));
        renderClasses(new File(out, "class_diagram.png"));
    }

    private static List<String> l(String... s) {
        return new ArrayList<String>(Arrays.asList(s));
    }

    // ================================================================== ER

    private static void renderEr(File file) throws Exception {
        Box dep = new Box("departments", "table", l(
                "PK  id            SERIAL",
                "    name          VARCHAR(100)  NOT NULL UNIQUE",
                "    location      VARCHAR(100)",
                "    phone         VARCHAR(20)"), l());
        Box emp = new Box("employees", "table", l(
                "PK  id            SERIAL",
                "    last_name     VARCHAR(50)   NOT NULL",
                "    first_name    VARCHAR(50)   NOT NULL",
                "    middle_name   VARCHAR(50)",
                "    position      VARCHAR(100)  NOT NULL",
                "    hire_date     DATE          NOT NULL",
                "    salary        NUMERIC(10,2) NOT NULL CHECK (salary > 0)",
                "    email         VARCHAR(100)  UNIQUE",
                "FK  department_id INTEGER       NOT NULL"), l());

        BufferedImage probe = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        dep.measure(pg);
        emp.measure(pg);
        pg.dispose();

        dep.x = 60;
        dep.y = 150;
        emp.x = dep.x + dep.w + 300;
        emp.y = 100;
        int width = (int) (emp.x + emp.w + 60);
        int height = (int) (emp.y + emp.h + 110);

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = prepare(img);
        g.setFont(TITLE);
        g.setColor(new Color(0x1F3D63));
        g.drawString("ER-діаграма бази даних kursach_hr", 60, 55);

        // зв'язок 1:N з нотацією «воронячої лапки»
        double y1 = dep.y + dep.headerH() + 10 + LINE_H * 0.6;
        double yFk = emp.y + emp.headerH() + 5 + 8 * LINE_H + LINE_H * 0.6;
        double xa = dep.x + dep.w;
        double xb = emp.x;
        double xm = xb - 70;
        g.setColor(LINE);
        g.setStroke(new BasicStroke(1.8f));
        g.drawLine((int) xa, (int) y1, (int) xm, (int) y1);
        g.drawLine((int) xm, (int) y1, (int) xm, (int) yFk);
        g.drawLine((int) xm, (int) yFk, (int) xb, (int) yFk);
        // «рівно один» біля departments
        g.drawLine((int) xa + 14, (int) y1 - 9, (int) xa + 14, (int) y1 + 9);
        g.drawLine((int) xa + 22, (int) y1 - 9, (int) xa + 22, (int) y1 + 9);
        // «нуль або багато» біля employees
        g.drawLine((int) xb, (int) yFk - 10, (int) xb - 18, (int) yFk);
        g.drawLine((int) xb, (int) yFk + 10, (int) xb - 18, (int) yFk);
        g.drawOval((int) xb - 36, (int) yFk - 7, 14, 14);

        g.setFont(LABEL);
        String[] lbl = {"1 : N", "employees.department_id →", "departments.id", "ON DELETE RESTRICT"};
        for (int i = 0; i < lbl.length; i++) {
            g.drawString(lbl[i], (int) xa + 40, (int) y1 + 40 + i * 16);
        }

        drawBox(g, dep);
        drawBox(g, emp);

        g.setFont(LABEL);
        g.setColor(new Color(0x5A6B80));
        g.drawString("PK — первинний ключ, FK — зовнішній ключ. Один підрозділ має нуль або багато працівників; "
                + "кожен працівник належить рівно одному підрозділу.", 60, height - 40);
        g.dispose();
        ImageIO.write(img, "png", file);
        System.out.println("saved " + file);
    }

    // ================================================================== UML

    private static void renderClasses(File file) throws Exception {
        Map<String, Box> b = new LinkedHashMap<String, Box>();
        // ui
        b.put("App", new Box("App", null, l(), l("+ start(Stage)", "+ showLogin()", "+ showMain(ConnectionManager)")));
        b.put("Launcher", new Box("Launcher", null, l(), l("+ main(String[])")));
        b.put("LoginView", new Box("LoginView", null,
                l("- hostField, portField : TextField", "- databaseField, userField : TextField",
                        "- passwordField : PasswordField"),
                l("- connect()")));
        b.put("MainView", new Box("MainView", null,
                l("- service : HrService", "- exchangeService : JsonExchangeService"),
                l("+ refreshAll()", "+ exportJson(Path)", "+ importJson(Path)", "+ setStatus(String)")));
        b.put("Dialogs", new Box("Dialogs", "utility", l(),
                l("+ error(Window, Throwable)", "+ info(Window, String, String)", "+ confirm(...) : boolean")));
        b.put("DepartmentsTab", new Box("DepartmentsTab", null,
                l("- departmentTable : TableView", "- employeeTable : TableView", "- sortBox : ComboBox<SortOrder>"),
                l("+ refresh()", "- addDepartment()", "- deleteDepartment()", "- transferAll()")));
        b.put("EmployeesTab", new Box("EmployeesTab", null,
                l("- table : TableView<Employee>", "- searchField : TextField"),
                l("+ refresh()", "+ addEmployee(Department)", "- editEmployee()", "- deleteEmployee()")));
        b.put("SalaryFundTab", new Box("SalaryFundTab", null,
                l("- table : TableView", "- chart : PieChart"), l("+ refresh()")));
        b.put("FormDialog", new Box("FormDialog<T>", "abstract", l("# form : GridPane"),
                l("# collect() : T", "+ showError(String)")));
        b.put("EmployeeDialog", new Box("EmployeeDialog", null, l(), l("# collect() : Employee")));
        b.put("DepartmentDialog", new Box("DepartmentDialog", null, l(), l("# collect() : Department")));
        b.put("TransferDialog", new Box("TransferDialog", null, l(), l("# collect() : Department")));
        // service
        b.put("HrService", new Box("HrService", null, l(),
                l("+ getDepartmentStatistics() : List<DepartmentStatistics>",
                        "+ saveDepartment(Department)", "+ deleteDepartment(Department)",
                        "+ getEmployeesOfDepartment(int) : List<Employee>",
                        "+ searchEmployeesByLastName(String) : List<Employee>",
                        "+ saveEmployee(Employee)", "+ deleteEmployee(Employee)",
                        "+ transferAllEmployees(Department, Department) : int",
                        "+ getSalaryFundReport() : SalaryFundReport")));
        b.put("JsonExchangeService", new Box("JsonExchangeService", null, l("- gson : Gson"),
                l("+ exportToFile(Path) : int[]", "+ importFromFile(Path) : ImportResult",
                        "+ parseAndValidate(String) : DataPackage")));
        b.put("StatisticsCalculator", new Box("StatisticsCalculator", "utility", l(),
                l("+ sort(List, SortOrder) : List", "+ buildSalaryFundReport(List) : SalaryFundReport",
                        "+ sharePercent(BigDecimal, BigDecimal) : double")));
        b.put("Validator", new Box("Validator", "utility", l(),
                l("+ validateDepartment(Department)", "+ validateEmployee(Employee)",
                        "+ parseSalary(String) : BigDecimal")));
        // db
        b.put("ConnectionManager", new Box("ConnectionManager", null,
                l("- url : String", "- user : String", "- password : String"),
                l("+ getConnection() : Connection", "+ testConnection()")));
        b.put("DepartmentDao", new Box("DepartmentDao", null, l(),
                l("+ findAll(Connection) : List<Department>",
                        "+ findAllWithStatistics(Connection) : List",
                        "+ findByName(Connection, String) : Department",
                        "+ insert(Connection, Department)", "+ update(Connection, Department) : boolean",
                        "+ delete(Connection, int) : boolean")));
        b.put("EmployeeDao", new Box("EmployeeDao", null, l(),
                l("+ findAll(Connection) : List<Employee>", "+ findByDepartment(Connection, int) : List",
                        "+ searchByLastName(Connection, String) : List", "+ insert(Connection, Employee)",
                        "+ update(Connection, Employee) : boolean", "+ delete(Connection, int) : boolean",
                        "+ transferAll(Connection, int, int) : int")));
        // model
        b.put("Department", new Box("Department", null,
                l("- id : int", "- name : String", "- location : String", "- phone : String"), l("+ isNew() : boolean")));
        b.put("Employee", new Box("Employee", null,
                l("- id : int", "- lastName, firstName, middleName : String", "- position : String",
                        "- hireDate : LocalDate", "- salary : BigDecimal", "- email : String",
                        "- departmentId : int", "- departmentName : String"),
                l("+ getFullName() : String", "+ copy() : Employee")));
        b.put("DepartmentStatistics", new Box("DepartmentStatistics", null,
                l("- department : Department", "- employeeCount : int", "- salaryFund : BigDecimal",
                        "- sharePercent : double"), l()));
        b.put("SalaryFundReport", new Box("SalaryFundReport", null,
                l("- totalFund : BigDecimal", "- totalEmployees : int", "- rows : List<DepartmentStatistics>"), l()));
        b.put("DataPackage", new Box("DataPackage", null,
                l("- exportedAt : String", "- departments : List<Department>", "- employees : List<Employee>"), l()));
        b.put("ImportResult", new Box("ImportResult", null,
                l("- departmentsAdded, departmentsUpdated : int", "- employeesAdded, employeesUpdated : int"), l()));
        // exception
        b.put("AppException", new Box("AppException", null, l(), l()));
        b.put("ValidationException", new Box("ValidationException", null, l("- errors : List<String>"), l()));
        b.put("DataAccessException", new Box("DataAccessException", null, l("- sqlState : String"), l()));
        b.put("BusinessRuleException", new Box("BusinessRuleException", null, l(), l()));

        BufferedImage probe = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        for (Box box : b.values()) {
            box.measure(pg);
        }
        pg.dispose();

        double gap = 55;
        // ряд 1: ui
        double y0 = 130;
        double x = 60;
        x = column(x, y0, gap, b.get("Launcher"), b.get("App"), b.get("LoginView"));
        x = column(x, y0, gap, b.get("MainView"));
        x = column(x, y0, gap, b.get("DepartmentsTab"), b.get("EmployeesTab"), b.get("SalaryFundTab"));
        x = column(x, y0, gap, b.get("TransferDialog"), b.get("FormDialog"), b.get("DepartmentDialog"), b.get("Dialogs"));
        x = column(x, y0 + 120, gap, b.get("EmployeeDialog"));
        double row1Bottom = bottom(b.values(), "App", "Launcher", "LoginView", "MainView", "Dialogs", "DepartmentsTab",
                "EmployeesTab", "SalaryFundTab", "FormDialog", "EmployeeDialog", "DepartmentDialog", "TransferDialog");

        // ряд 2: service + db
        double y1 = row1Bottom + 140;
        x = 60;
        x = column(x, y1, gap, b.get("Validator"), b.get("StatisticsCalculator"));
        x = column(x + 40, y1, gap, b.get("HrService"), b.get("JsonExchangeService"));
        x = column(x + 70, y1 + 400, gap, b.get("ConnectionManager"));
        x = column(x + 40, y1, gap, b.get("DepartmentDao"), b.get("EmployeeDao"));
        double row2Bottom = bottom(b.values(), "Validator", "StatisticsCalculator", "HrService", "JsonExchangeService",
                "DepartmentDao", "ConnectionManager", "EmployeeDao");

        // ряд 3: model + exception
        double y2 = row2Bottom + 140;
        x = 60;
        x = column(x, y2, gap, b.get("DataPackage"), b.get("ImportResult"));
        x = column(x, y2, gap, b.get("Employee"));
        x = column(x + 60, y2, gap, b.get("Department"), b.get("DepartmentStatistics"));
        x = column(x, y2, gap, b.get("SalaryFundReport"));
        x = column(x + 60, y2, 35, b.get("AppException"));
        Box ve = b.get("ValidationException");
        Box de = b.get("DataAccessException");
        Box be = b.get("BusinessRuleException");
        Box ae = b.get("AppException");
        ve.x = ae.x - 60;
        ve.y = ae.y + 120;
        de.x = ve.x + ve.w + 25;
        de.y = ve.y;
        be.x = de.x + de.w + 25;
        be.y = ve.y;
        ae.x = ve.x + (be.x + be.w - ve.x) / 2 - ae.w / 2;

        List<Pkg> pkgs = new ArrayList<Pkg>();
        pkgs.add(new Pkg("ua.sumdu.mudryi (+ ui) — графічний інтерфейс JavaFX", b.get("Launcher"), b.get("App"),
                b.get("LoginView"), b.get("MainView"), b.get("Dialogs"), b.get("DepartmentsTab"), b.get("EmployeesTab"),
                b.get("SalaryFundTab"), b.get("FormDialog"), b.get("EmployeeDialog"), b.get("DepartmentDialog"),
                b.get("TransferDialog")));
        pkgs.add(new Pkg("service — прикладна логіка", b.get("Validator"), b.get("StatisticsCalculator"),
                b.get("HrService"), b.get("JsonExchangeService")));
        pkgs.add(new Pkg("db — доступ до даних (JDBC)", b.get("DepartmentDao"), b.get("ConnectionManager"),
                b.get("EmployeeDao")));
        pkgs.add(new Pkg("model — сутності предметної області", b.get("ImportResult"), b.get("DataPackage"),
                b.get("Employee"), b.get("Department"), b.get("DepartmentStatistics"), b.get("SalaryFundReport")));
        pkgs.add(new Pkg("exception", b.get("AppException"), b.get("ValidationException"),
                b.get("DataAccessException"), b.get("BusinessRuleException")));

        List<Edge> edges = new ArrayList<Edge>();
        edges.add(new Edge(b.get("Launcher"), b.get("App"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("App"), b.get("LoginView"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("App"), b.get("MainView"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("MainView"), b.get("DepartmentsTab"), EdgeType.COMPOSITION, null));
        edges.add(new Edge(b.get("MainView"), b.get("EmployeesTab"), EdgeType.COMPOSITION, null));
        edges.add(new Edge(b.get("MainView"), b.get("SalaryFundTab"), EdgeType.COMPOSITION, null));
        edges.add(new Edge(b.get("EmployeeDialog"), b.get("FormDialog"), EdgeType.INHERITANCE, null));
        edges.add(new Edge(b.get("DepartmentDialog"), b.get("FormDialog"), EdgeType.INHERITANCE, null));
        edges.add(new Edge(b.get("TransferDialog"), b.get("FormDialog"), EdgeType.INHERITANCE, null));
        edges.add(new Edge(b.get("DepartmentsTab"), b.get("TransferDialog"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("DepartmentsTab"), b.get("DepartmentDialog"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("EmployeesTab"), b.get("EmployeeDialog"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("MainView"), b.get("HrService"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("MainView"), b.get("JsonExchangeService"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("LoginView"), b.get("ConnectionManager"), EdgeType.DEPENDENCY, "«create»"));
        edges.add(new Edge(b.get("HrService"), b.get("ConnectionManager"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("HrService"), b.get("DepartmentDao"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("HrService"), b.get("EmployeeDao"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("HrService"), b.get("Validator"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("HrService"), b.get("StatisticsCalculator"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("JsonExchangeService"), b.get("ConnectionManager"), EdgeType.ASSOCIATION, null));
        edges.add(new Edge(b.get("JsonExchangeService"), b.get("DataPackage"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("JsonExchangeService"), b.get("ImportResult"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("JsonExchangeService"), b.get("Validator"), EdgeType.DEPENDENCY, null));
        edges.add(new Edge(b.get("DepartmentStatistics"), b.get("Department"), EdgeType.AGGREGATION, null));
        edges.add(new Edge(b.get("SalaryFundReport"), b.get("DepartmentStatistics"), EdgeType.AGGREGATION, "*"));
        edges.add(new Edge(b.get("DataPackage"), b.get("Employee"), EdgeType.AGGREGATION, "*"));
        edges.add(new Edge(b.get("Employee"), b.get("Department"), EdgeType.ASSOCIATION, "* → 1"));
        edges.add(new Edge(b.get("ValidationException"), b.get("AppException"), EdgeType.INHERITANCE, null));
        edges.add(new Edge(b.get("DataAccessException"), b.get("AppException"), EdgeType.INHERITANCE, null));
        edges.add(new Edge(b.get("BusinessRuleException"), b.get("AppException"), EdgeType.INHERITANCE, null));

        double maxX = 0;
        double maxY = 0;
        for (Box box : b.values()) {
            maxX = Math.max(maxX, box.x + box.w);
            maxY = Math.max(maxY, box.y + box.h);
        }
        int width = (int) maxX + 80;
        int height = (int) maxY + 110;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = prepare(img);
        g.setFont(TITLE);
        g.setColor(new Color(0x1F3D63));
        g.drawString("UML-діаграма класів застосунку «Облік підрозділів та працівників»", 60, 55);

        for (Pkg p : pkgs) {
            drawPackage(g, p);
        }
        for (Edge e : edges) {
            drawEdge(g, e);
        }
        for (Box box : b.values()) {
            drawBox(g, box);
        }
        drawLegend(g, 60, height - 45);
        g.dispose();
        ImageIO.write(img, "png", file);
        System.out.println("saved " + file);
    }

    private static double column(double x, double y, double gap, Box... boxes) {
        double maxW = 0;
        double cy = y;
        for (Box box : boxes) {
            box.x = x;
            box.y = cy;
            cy += box.h + gap;
            maxW = Math.max(maxW, box.w);
        }
        return x + maxW + gap + 15;
    }

    private static double bottom(java.util.Collection<Box> all, String... names) {
        double max = 0;
        List<String> list = Arrays.asList(names);
        for (Box box : all) {
            String key = box.name.startsWith("FormDialog") ? "FormDialog" : box.name;
            if (list.contains(key)) {
                max = Math.max(max, box.y + box.h);
            }
        }
        return max;
    }

    // ================================================================== малювання

    private static Graphics2D prepare(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    private static void drawPackage(Graphics2D g, Pkg p) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = 0;
        double maxY = 0;
        for (Box box : p.boxes) {
            minX = Math.min(minX, box.x);
            minY = Math.min(minY, box.y);
            maxX = Math.max(maxX, box.x + box.w);
            maxY = Math.max(maxY, box.y + box.h);
        }
        int x = (int) minX - 25;
        int y = (int) minY - 45;
        int w = (int) (maxX - minX) + 50;
        int h = (int) (maxY - minY) + 70;
        g.setColor(PKG_BG);
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setColor(PKG_BORDER);
        g.setStroke(new BasicStroke(1.4f));
        g.drawRoundRect(x, y, w, h, 14, 14);
        g.setFont(PKG);
        g.setColor(new Color(0x44546A));
        g.drawString(p.name, x + 14, y + 24);
    }

    private static void drawBox(Graphics2D g, Box box) {
        int x = (int) box.x;
        int y = (int) box.y;
        int w = (int) box.w;
        int h = (int) box.h;
        g.setColor(new Color(0, 0, 0, 25));
        g.fillRect(x + 3, y + 3, w, h);
        g.setColor(BODY);
        g.fillRect(x, y, w, h);
        g.setColor(HEADER);
        g.fillRect(x, y, w, (int) box.headerH());
        g.setColor(BORDER);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(x, y, w, h);

        int cy = y;
        if (box.stereotype != null) {
            g.setFont(STEREO);
            g.setColor(new Color(0x44546A));
            String st = "«" + box.stereotype + "»";
            g.drawString(st, x + (w - g.getFontMetrics().stringWidth(st)) / 2, cy + 16);
            cy += 14;
        }
        g.setFont("abstract".equals(box.stereotype) ? NAME.deriveFont(Font.BOLD | Font.ITALIC) : NAME);
        g.setColor(new Color(0x1F3D63));
        g.drawString(box.name, x + (w - g.getFontMetrics().stringWidth(box.name)) / 2, cy + 21);
        cy = y + (int) box.headerH();
        g.setColor(BORDER);
        g.drawLine(x, cy, x + w, cy);

        g.setFont(TEXT);
        g.setColor(Color.BLACK);
        int ty = cy + 5;
        for (String s : box.attrs) {
            ty += LINE_H;
            g.drawString(s, x + PAD, ty - 4);
        }
        cy += (int) box.sectionH(box.attrs);
        if (!box.methods.isEmpty() || !box.attrs.isEmpty()) {
            g.setColor(BORDER);
            g.drawLine(x, cy, x + w, cy);
        }
        g.setColor(Color.BLACK);
        ty = cy + 5;
        for (String s : box.methods) {
            ty += LINE_H;
            g.drawString(s, x + PAD, ty - 4);
        }
    }

    private static Point2D.Double clip(Box box, Point2D.Double towards) {
        Point2D.Double c = box.center();
        double dx = towards.x - c.x;
        double dy = towards.y - c.y;
        if (dx == 0 && dy == 0) {
            return c;
        }
        double tx = dx == 0 ? Double.MAX_VALUE : (box.w / 2) / Math.abs(dx);
        double ty = dy == 0 ? Double.MAX_VALUE : (box.h / 2) / Math.abs(dy);
        double t = Math.min(tx, ty);
        return new Point2D.Double(c.x + dx * t, c.y + dy * t);
    }

    private static void drawEdge(Graphics2D g, Edge e) {
        Point2D.Double a = clip(e.from, e.to.center());
        Point2D.Double z = clip(e.to, e.from.center());
        Stroke solid = new BasicStroke(1.5f);
        Stroke dashed = new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{7f, 5f}, 0f);
        g.setColor(LINE);
        g.setStroke(e.type == EdgeType.DEPENDENCY ? dashed : solid);

        double ang = Math.atan2(z.y - a.y, z.x - a.x);
        double endX = z.x;
        double endY = z.y;
        double startX = a.x;
        double startY = a.y;
        if (e.type == EdgeType.INHERITANCE) {
            endX = z.x - 16 * Math.cos(ang);
            endY = z.y - 16 * Math.sin(ang);
        }
        if (e.type == EdgeType.COMPOSITION || e.type == EdgeType.AGGREGATION) {
            startX = a.x + 22 * Math.cos(ang);
            startY = a.y + 22 * Math.sin(ang);
        }
        g.drawLine((int) startX, (int) startY, (int) endX, (int) endY);
        g.setStroke(solid);

        if (e.type == EdgeType.INHERITANCE) {
            Polygon tri = new Polygon();
            tri.addPoint((int) z.x, (int) z.y);
            tri.addPoint((int) (z.x - 16 * Math.cos(ang - 0.45)), (int) (z.y - 16 * Math.sin(ang - 0.45)));
            tri.addPoint((int) (z.x - 16 * Math.cos(ang + 0.45)), (int) (z.y - 16 * Math.sin(ang + 0.45)));
            g.setColor(Color.WHITE);
            g.fillPolygon(tri);
            g.setColor(LINE);
            g.drawPolygon(tri);
        } else if (e.type == EdgeType.COMPOSITION || e.type == EdgeType.AGGREGATION) {
            Polygon d = new Polygon();
            d.addPoint((int) a.x, (int) a.y);
            d.addPoint((int) (a.x + 11 * Math.cos(ang - 0.5)), (int) (a.y + 11 * Math.sin(ang - 0.5)));
            d.addPoint((int) (a.x + 22 * Math.cos(ang)), (int) (a.y + 22 * Math.sin(ang)));
            d.addPoint((int) (a.x + 11 * Math.cos(ang + 0.5)), (int) (a.y + 11 * Math.sin(ang + 0.5)));
            g.setColor(e.type == EdgeType.COMPOSITION ? LINE : Color.WHITE);
            g.fillPolygon(d);
            g.setColor(LINE);
            g.drawPolygon(d);
            arrowHead(g, z, ang);
        } else {
            arrowHead(g, z, ang);
        }
        if (e.label != null) {
            g.setFont(LABEL);
            g.setColor(new Color(0x2F3B4C));
            int lx = (int) ((a.x + z.x) / 2) + 6;
            int ly = (int) ((a.y + z.y) / 2) - 6;
            g.drawString(e.label, lx, ly);
        }
    }

    private static void arrowHead(Graphics2D g, Point2D.Double p, double ang) {
        g.drawLine((int) p.x, (int) p.y, (int) (p.x - 12 * Math.cos(ang - 0.4)), (int) (p.y - 12 * Math.sin(ang - 0.4)));
        g.drawLine((int) p.x, (int) p.y, (int) (p.x - 12 * Math.cos(ang + 0.4)), (int) (p.y - 12 * Math.sin(ang + 0.4)));
    }

    private static void drawLegend(Graphics2D g, int x, int y) {
        g.setFont(LABEL);
        g.setColor(new Color(0x5A6B80));
        g.drawString("Позначення: суцільна лінія зі стрілкою — асоціація; пунктир — залежність (використання); "
                + "порожній трикутник — успадкування; зафарбований ромб — композиція; порожній ромб — агрегація. "
                + "+ public, - private, # protected.", x, y);
    }
}
