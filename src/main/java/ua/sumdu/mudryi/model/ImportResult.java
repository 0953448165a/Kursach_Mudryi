package ua.sumdu.mudryi.model;

/**
 * Підсумок імпорту JSON-файла.
 */
public class ImportResult {

    private int departmentsAdded;
    private int departmentsUpdated;
    private int employeesAdded;
    private int employeesUpdated;

    public void departmentAdded() {
        departmentsAdded++;
    }

    public void departmentUpdated() {
        departmentsUpdated++;
    }

    public void employeeAdded() {
        employeesAdded++;
    }

    public void employeeUpdated() {
        employeesUpdated++;
    }

    public int getDepartmentsAdded() {
        return departmentsAdded;
    }

    public int getDepartmentsUpdated() {
        return departmentsUpdated;
    }

    public int getEmployeesAdded() {
        return employeesAdded;
    }

    public int getEmployeesUpdated() {
        return employeesUpdated;
    }

    @Override
    public String toString() {
        return "Підрозділи: додано " + departmentsAdded + ", оновлено " + departmentsUpdated
                + ".\nПрацівники: додано " + employeesAdded + ", оновлено " + employeesUpdated + ".";
    }
}
