package ua.sumdu.mudryi.service;

import ua.sumdu.mudryi.model.DepartmentStatistics;
import ua.sumdu.mudryi.model.SalaryFundReport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Обчислення над агрегованими даними підрозділів (без звернення до БД, тому легко тестується).
 */
public final class StatisticsCalculator {

    /** Порядок сортування підрозділів за кількістю працівників. */
    public enum SortOrder {
        BY_COUNT_DESC("За кількістю працівників ↓"),
        BY_COUNT_ASC("За кількістю працівників ↑"),
        BY_NAME("За назвою (А–Я)");

        private final String title;

        SortOrder(String title) {
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    private StatisticsCalculator() {
    }

    /**
     * Повертає новий відсортований список. При однаковій кількості працівників — за назвою.
     */
    public static List<DepartmentStatistics> sort(List<DepartmentStatistics> source, SortOrder order) {
        List<DepartmentStatistics> result = new ArrayList<DepartmentStatistics>(source);
        Comparator<DepartmentStatistics> byName = new Comparator<DepartmentStatistics>() {
            @Override
            public int compare(DepartmentStatistics a, DepartmentStatistics b) {
                return a.getDepartmentName().compareToIgnoreCase(b.getDepartmentName());
            }
        };
        Comparator<DepartmentStatistics> byCount = new Comparator<DepartmentStatistics>() {
            @Override
            public int compare(DepartmentStatistics a, DepartmentStatistics b) {
                return Integer.compare(a.getEmployeeCount(), b.getEmployeeCount());
            }
        };
        if (order == SortOrder.BY_COUNT_ASC) {
            result.sort(byCount.thenComparing(byName));
        } else if (order == SortOrder.BY_COUNT_DESC) {
            result.sort(byCount.reversed().thenComparing(byName));
        } else {
            result.sort(byName);
        }
        return result;
    }

    /**
     * Формує звіт про фонд зарплати: загальна сума по всіх підрозділах та частка кожного (%).
     * Частки округлюються до сотих; якщо загальний фонд 0 — частки дорівнюють 0.
     */
    public static SalaryFundReport buildSalaryFundReport(List<DepartmentStatistics> stats) {
        BigDecimal total = BigDecimal.ZERO;
        int employees = 0;
        for (DepartmentStatistics s : stats) {
            total = total.add(s.getSalaryFund());
            employees += s.getEmployeeCount();
        }
        for (DepartmentStatistics s : stats) {
            s.setSharePercent(sharePercent(s.getSalaryFund(), total));
        }
        List<DepartmentStatistics> rows = new ArrayList<DepartmentStatistics>(stats);
        rows.sort(new Comparator<DepartmentStatistics>() {
            @Override
            public int compare(DepartmentStatistics a, DepartmentStatistics b) {
                return b.getSalaryFund().compareTo(a.getSalaryFund());
            }
        });
        return new SalaryFundReport(total, employees, rows);
    }

    public static double sharePercent(BigDecimal part, BigDecimal total) {
        if (total == null || total.signum() == 0 || part == null) {
            return 0.0;
        }
        return part.multiply(BigDecimal.valueOf(100))
                .divide(total, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
