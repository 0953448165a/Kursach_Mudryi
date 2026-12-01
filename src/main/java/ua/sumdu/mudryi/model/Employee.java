package ua.sumdu.mudryi.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Працівник (рядок таблиці employees).
 * Поле departmentName не зберігається у таблиці employees — воно заповнюється
 * з таблиці departments через JOIN і використовується для відображення та JSON-обміну.
 */
public class Employee {

    private int id;
    private String lastName;
    private String firstName;
    private String middleName;
    private String position;
    private LocalDate hireDate;
    private BigDecimal salary;
    private String email;
    private int departmentId;
    private String departmentName;

    public Employee() {
    }

    public Employee(int id, String lastName, String firstName, String middleName, String position,
                    LocalDate hireDate, BigDecimal salary, String email, int departmentId, String departmentName) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.position = position;
        this.hireDate = hireDate;
        this.salary = salary;
        this.email = email;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
    }

    /** Копія об'єкта — використовується діалогом редагування, щоб не псувати дані в таблиці до збереження. */
    public Employee copy() {
        return new Employee(id, lastName, firstName, middleName, position, hireDate, salary, email,
                departmentId, departmentName);
    }

    public String getFullName() {
        StringBuilder sb = new StringBuilder();
        sb.append(lastName).append(' ').append(firstName);
        if (middleName != null && !middleName.isBlank()) {
            sb.append(' ').append(middleName);
        }
        return sb.toString();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    public void setSalary(BigDecimal salary) {
        this.salary = salary;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(int departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public boolean isNew() {
        return id <= 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Employee)) {
            return false;
        }
        Employee other = (Employee) o;
        return id == other.id
                && Objects.equals(lastName, other.lastName)
                && Objects.equals(firstName, other.firstName)
                && Objects.equals(hireDate, other.hireDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, lastName, firstName, hireDate);
    }

    @Override
    public String toString() {
        return getFullName() + " (" + position + ")";
    }
}
