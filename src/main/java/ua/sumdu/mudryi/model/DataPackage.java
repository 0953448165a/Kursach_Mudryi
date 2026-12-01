package ua.sumdu.mudryi.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Структура JSON-файла для експорту/імпорту даних про підрозділи та працівників.
 * <pre>
 * {
 *   "exportedAt": "2026-12-01T14:00:00",
 *   "departments": [ {"name": "...", "location": "...", "phone": "..."} ],
 *   "employees":   [ {"lastName": "...", ..., "departmentName": "..."} ]
 * }
 * </pre>
 */
public class DataPackage {

    private String exportedAt;
    private List<Department> departments = new ArrayList<Department>();
    private List<Employee> employees = new ArrayList<Employee>();

    public String getExportedAt() {
        return exportedAt;
    }

    public void setExportedAt(String exportedAt) {
        this.exportedAt = exportedAt;
    }

    public List<Department> getDepartments() {
        return departments;
    }

    public void setDepartments(List<Department> departments) {
        this.departments = departments;
    }

    public List<Employee> getEmployees() {
        return employees;
    }

    public void setEmployees(List<Employee> employees) {
        this.employees = employees;
    }
}
