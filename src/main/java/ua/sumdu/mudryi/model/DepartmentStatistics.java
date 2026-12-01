package ua.sumdu.mudryi.model;

import java.math.BigDecimal;

/**
 * Агреговані показники підрозділу: кількість працівників, фонд заробітної плати
 * та частка підрозділу в загальному фонді (у відсотках).
 */
public class DepartmentStatistics {

    private final Department department;
    private final int employeeCount;
    private final BigDecimal salaryFund;
    private double sharePercent;

    public DepartmentStatistics(Department department, int employeeCount, BigDecimal salaryFund) {
        if (department == null) {
            throw new IllegalArgumentException("Підрозділ не може бути null.");
        }
        this.department = department;
        this.employeeCount = employeeCount;
        this.salaryFund = salaryFund == null ? BigDecimal.ZERO : salaryFund;
    }

    public Department getDepartment() {
        return department;
    }

    public int getDepartmentId() {
        return department.getId();
    }

    public String getDepartmentName() {
        return department.getName();
    }

    public String getLocation() {
        return department.getLocation();
    }

    public String getPhone() {
        return department.getPhone();
    }

    public int getEmployeeCount() {
        return employeeCount;
    }

    public BigDecimal getSalaryFund() {
        return salaryFund;
    }

    public double getSharePercent() {
        return sharePercent;
    }

    public void setSharePercent(double sharePercent) {
        this.sharePercent = sharePercent;
    }

    @Override
    public String toString() {
        return department.getName() + " (" + employeeCount + ")";
    }
}
