package ua.sumdu.mudryi.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Звіт про фонд заробітної плати: загальний фонд і показники кожного підрозділу.
 */
public class SalaryFundReport {

    private final BigDecimal totalFund;
    private final int totalEmployees;
    private final List<DepartmentStatistics> rows;

    public SalaryFundReport(BigDecimal totalFund, int totalEmployees, List<DepartmentStatistics> rows) {
        this.totalFund = totalFund;
        this.totalEmployees = totalEmployees;
        this.rows = new ArrayList<DepartmentStatistics>(rows);
    }

    public BigDecimal getTotalFund() {
        return totalFund;
    }

    public int getTotalEmployees() {
        return totalEmployees;
    }

    public List<DepartmentStatistics> getRows() {
        return Collections.unmodifiableList(rows);
    }
}
