package ua.sumdu.mudryi.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ua.sumdu.mudryi.model.DepartmentStatistics;
import ua.sumdu.mudryi.model.SalaryFundReport;
import ua.sumdu.mudryi.service.HrService;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Вкладка «Фонд заробітної плати» (варіант 4, до 85 балів):
 * загальний фонд за всіма підрозділами та частка кожного підрозділу у загальному фонді.
 */
public class SalaryFundTab extends Tab {

    private final HrService service;
    private final MainView main;
    private final TableView<DepartmentStatistics> table = new TableView<DepartmentStatistics>();
    private final PieChart chart = new PieChart();
    private final Label totalValue = new Label();
    private final Label employeesValue = new Label();
    private final Label averageValue = new Label();
    private final Label departmentsValue = new Label();

    public SalaryFundTab(HrService service, MainView main) {
        super("Фонд заробітної плати");
        this.service = service;
        this.main = main;
        setClosable(false);
        build();
    }

    private void build() {
        HBox cards = new HBox(12,
                card("Загальний фонд ЗП, грн / міс.", totalValue),
                card("Підрозділів", departmentsValue),
                card("Працівників", employeesValue),
                card("Середня зарплата, грн", averageValue));
        cards.setPadding(new Insets(10, 10, 4, 10));

        table.getColumns().add(Tables.column("Підрозділ", 220, DepartmentStatistics::getDepartmentName));
        table.getColumns().add(Tables.numberColumn("Працівників", 95, DepartmentStatistics::getEmployeeCount));
        TableColumn<DepartmentStatistics, BigDecimal> fund =
                Tables.column("Фонд ЗП, грн", 140, DepartmentStatistics::getSalaryFund);
        fund.setCellFactory(Formats.<DepartmentStatistics>moneyCell());
        table.getColumns().add(fund);
        TableColumn<DepartmentStatistics, Double> share =
                Tables.column("Частка у фонді", 110, DepartmentStatistics::getSharePercent);
        share.setCellFactory(Formats.<DepartmentStatistics>percentCell());
        table.getColumns().add(share);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Немає даних"));

        chart.setTitle("Частка підрозділів у загальному фонді ЗП");
        // підписи з назвами накладаються при малих частках, тому назви й відсотки — у легенді
        chart.setLabelsVisible(false);
        chart.setLegendVisible(true);
        chart.setLegendSide(javafx.geometry.Side.BOTTOM);
        chart.setAnimated(false);

        VBox left = new VBox(table);
        left.setPadding(new Insets(8));
        VBox.setVgrow(table, Priority.ALWAYS);
        SplitPane split = new SplitPane(left, chart);
        split.setDividerPositions(0.5);

        BorderPane pane = new BorderPane(split);
        pane.setTop(cards);
        setContent(pane);
    }

    private VBox card(String title, Label value) {
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        value.getStyleClass().add("card-value");
        VBox box = new VBox(4, t, value);
        box.getStyleClass().add("card");
        box.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    public void refresh() {
        try {
            SalaryFundReport report = service.getSalaryFundReport();
            table.getItems().setAll(report.getRows());
            totalValue.setText(Formats.money(report.getTotalFund()));
            employeesValue.setText(String.valueOf(report.getTotalEmployees()));
            departmentsValue.setText(String.valueOf(report.getRows().size()));
            if (report.getTotalEmployees() > 0) {
                BigDecimal avg = report.getTotalFund()
                        .divide(BigDecimal.valueOf(report.getTotalEmployees()), 2, RoundingMode.HALF_UP);
                averageValue.setText(Formats.money(avg));
            } else {
                averageValue.setText("—");
            }
            chart.getData().clear();
            for (DepartmentStatistics s : report.getRows()) {
                if (s.getSalaryFund().signum() > 0) {
                    chart.getData().add(new PieChart.Data(
                            s.getDepartmentName() + " — " + Formats.percent(s.getSharePercent()),
                            s.getSalaryFund().doubleValue()));
                }
            }
        } catch (RuntimeException ex) {
            Dialogs.error(main.getWindow(), ex);
        }
    }
}
