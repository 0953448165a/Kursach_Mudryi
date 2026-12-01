package ua.sumdu.mudryi.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.DepartmentStatistics;
import ua.sumdu.mudryi.model.SalaryFundReport;
import ua.sumdu.mudryi.service.StatisticsCalculator.SortOrder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatisticsCalculatorTest {

    private static DepartmentStatistics stat(int id, String name, int count, String fund) {
        return new DepartmentStatistics(new Department(id, name, null, null), count, new BigDecimal(fund));
    }

    private static List<DepartmentStatistics> sample() {
        List<DepartmentStatistics> list = new ArrayList<DepartmentStatistics>();
        list.add(stat(1, "Бухгалтерія", 3, "30000"));
        list.add(stat(2, "Розробка", 6, "60000"));
        list.add(stat(3, "Кадри", 0, "0"));
        list.add(stat(4, "Архів", 3, "10000"));
        return list;
    }

    @Test
    void sortByCountDescendingThenByName() {
        List<DepartmentStatistics> sorted = StatisticsCalculator.sort(sample(), SortOrder.BY_COUNT_DESC);
        assertEquals("Розробка", sorted.get(0).getDepartmentName());
        assertEquals("Архів", sorted.get(1).getDepartmentName());
        assertEquals("Бухгалтерія", sorted.get(2).getDepartmentName());
        assertEquals("Кадри", sorted.get(3).getDepartmentName());
    }

    @Test
    void sortByCountAscending() {
        List<DepartmentStatistics> sorted = StatisticsCalculator.sort(sample(), SortOrder.BY_COUNT_ASC);
        assertEquals(0, sorted.get(0).getEmployeeCount());
        assertEquals(6, sorted.get(3).getEmployeeCount());
    }

    @Test
    void sortDoesNotModifySource() {
        List<DepartmentStatistics> source = sample();
        StatisticsCalculator.sort(source, SortOrder.BY_NAME);
        assertEquals("Бухгалтерія", source.get(0).getDepartmentName());
    }

    @Test
    void salaryFundReportComputesTotalAndShares() {
        SalaryFundReport report = StatisticsCalculator.buildSalaryFundReport(sample());
        assertEquals(0, new BigDecimal("100000").compareTo(report.getTotalFund()));
        assertEquals(12, report.getTotalEmployees());
        // рядки впорядковані за спаданням фонду
        assertEquals("Розробка", report.getRows().get(0).getDepartmentName());
        assertEquals(60.0, report.getRows().get(0).getSharePercent(), 1e-9);
        assertEquals(30.0, report.getRows().get(1).getSharePercent(), 1e-9);
        assertEquals(10.0, report.getRows().get(2).getSharePercent(), 1e-9);
        assertEquals(0.0, report.getRows().get(3).getSharePercent(), 1e-9);
    }

    @Test
    void sharesAreRoundedAndZeroTotalIsSafe() {
        assertEquals(33.33, StatisticsCalculator.sharePercent(new BigDecimal("1"), new BigDecimal("3")), 1e-9);
        assertEquals(0.0, StatisticsCalculator.sharePercent(new BigDecimal("5"), BigDecimal.ZERO), 1e-9);
        List<DepartmentStatistics> empty = new ArrayList<DepartmentStatistics>();
        empty.add(stat(1, "Порожній", 0, "0"));
        SalaryFundReport report = StatisticsCalculator.buildSalaryFundReport(empty);
        assertEquals(0, BigDecimal.ZERO.compareTo(report.getTotalFund()));
        assertEquals(0.0, report.getRows().get(0).getSharePercent(), 1e-9);
    }
}
