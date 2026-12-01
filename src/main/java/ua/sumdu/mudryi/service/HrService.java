package ua.sumdu.mudryi.service;

import ua.sumdu.mudryi.db.ConnectionManager;
import ua.sumdu.mudryi.db.DepartmentDao;
import ua.sumdu.mudryi.db.EmployeeDao;
import ua.sumdu.mudryi.exception.BusinessRuleException;
import ua.sumdu.mudryi.exception.DataAccessException;
import ua.sumdu.mudryi.exception.ValidationException;
import ua.sumdu.mudryi.model.Department;
import ua.sumdu.mudryi.model.DepartmentStatistics;
import ua.sumdu.mudryi.model.Employee;
import ua.sumdu.mudryi.model.SalaryFundReport;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Прикладна логіка роботи з підрозділами та працівниками.
 * Відкриває з'єднання, керує транзакціями, валідує дані та перетворює SQLException
 * на DataAccessException зі зрозумілим повідомленням.
 */
public class HrService {

    private final ConnectionManager connectionManager;
    private final DepartmentDao departmentDao;
    private final EmployeeDao employeeDao;

    public HrService(ConnectionManager connectionManager) {
        this(connectionManager, new DepartmentDao(), new EmployeeDao());
    }

    public HrService(ConnectionManager connectionManager, DepartmentDao departmentDao, EmployeeDao employeeDao) {
        this.connectionManager = connectionManager;
        this.departmentDao = departmentDao;
        this.employeeDao = employeeDao;
    }

    // ---------------------------------------------------------------- підрозділи

    public List<Department> getDepartments() {
        try (Connection c = connectionManager.getConnection()) {
            return departmentDao.findAll(c);
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося отримати список підрозділів.", e);
        }
    }

    /** Список підрозділів із кількістю працівників (варіант 4, до 75 балів). */
    public List<DepartmentStatistics> getDepartmentStatistics() {
        try (Connection c = connectionManager.getConnection()) {
            return departmentDao.findAllWithStatistics(c);
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося отримати статистику підрозділів.", e);
        }
    }

    public void saveDepartment(Department department) {
        Validator.validateDepartment(department);
        department.setName(department.getName().trim());
        try (Connection c = connectionManager.getConnection()) {
            Department sameName = departmentDao.findByName(c, department.getName());
            if (sameName != null && sameName.getId() != department.getId()) {
                throw new ValidationException("Підрозділ із назвою «" + department.getName() + "» уже існує.");
            }
            if (department.isNew()) {
                departmentDao.insert(c, department);
            } else if (!departmentDao.update(c, department)) {
                throw new BusinessRuleException("Підрозділ не знайдено — можливо, його вже видалено.");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося зберегти підрозділ.", e);
        }
    }

    public void deleteDepartment(Department department) {
        try (Connection c = connectionManager.getConnection()) {
            int count = employeeDao.countByDepartment(c, department.getId());
            if (count > 0) {
                throw new BusinessRuleException("У підрозділі «" + department.getName() + "» є працівники (" + count
                        + "). Спочатку переведіть їх до іншого підрозділу або видаліть.");
            }
            if (!departmentDao.delete(c, department.getId())) {
                throw new BusinessRuleException("Підрозділ не знайдено — можливо, його вже видалено.");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося видалити підрозділ.", e);
        }
    }

    // ---------------------------------------------------------------- працівники

    public List<Employee> getEmployees() {
        try (Connection c = connectionManager.getConnection()) {
            return employeeDao.findAll(c);
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося отримати список працівників.", e);
        }
    }

    public List<Employee> getEmployeesOfDepartment(int departmentId) {
        try (Connection c = connectionManager.getConnection()) {
            return employeeDao.findByDepartment(c, departmentId);
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося отримати працівників підрозділу.", e);
        }
    }

    public List<Employee> searchEmployeesByLastName(String fragment) {
        if (fragment == null || fragment.isBlank()) {
            return getEmployees();
        }
        try (Connection c = connectionManager.getConnection()) {
            return employeeDao.searchByLastName(c, fragment);
        } catch (SQLException e) {
            throw new DataAccessException("Помилка пошуку працівників.", e);
        }
    }

    public void saveEmployee(Employee employee) {
        Validator.validateEmployee(employee);
        trim(employee);
        try (Connection c = connectionManager.getConnection()) {
            if (employee.getEmail() != null) {
                Employee sameEmail = employeeDao.findByEmail(c, employee.getEmail());
                if (sameEmail != null && sameEmail.getId() != employee.getId()) {
                    throw new ValidationException("E-mail " + employee.getEmail() + " уже використовується працівником "
                            + sameEmail.getFullName() + ".");
                }
            }
            if (departmentDao.findById(c, employee.getDepartmentId()) == null) {
                throw new ValidationException("Обраний підрозділ не існує. Оновіть список підрозділів.");
            }
            if (employee.isNew()) {
                employeeDao.insert(c, employee);
            } else if (!employeeDao.update(c, employee)) {
                throw new BusinessRuleException("Працівника не знайдено — можливо, його вже видалено.");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося зберегти працівника.", e);
        }
    }

    public void deleteEmployee(Employee employee) {
        try (Connection c = connectionManager.getConnection()) {
            if (!employeeDao.delete(c, employee.getId())) {
                throw new BusinessRuleException("Працівника не знайдено — можливо, його вже видалено.");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося видалити працівника.", e);
        }
    }

    // ---------------------------------------------------------------- варіант 4, до 85 балів

    /**
     * Переводить усіх працівників підрозділу from до підрозділу to в одній транзакції.
     *
     * @return кількість переведених працівників
     */
    public int transferAllEmployees(Department from, Department to) {
        if (from == null || to == null) {
            throw new ValidationException("Оберіть вихідний і цільовий підрозділи.");
        }
        if (from.getId() == to.getId()) {
            throw new ValidationException("Вихідний і цільовий підрозділи мають відрізнятися.");
        }
        try (Connection c = connectionManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (departmentDao.findById(c, to.getId()) == null) {
                    throw new BusinessRuleException("Цільовий підрозділ не існує.");
                }
                int moved = employeeDao.transferAll(c, from.getId(), to.getId());
                c.commit();
                return moved;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося перевести працівників.", e);
        }
    }

    /** Загальний фонд заробітної плати та частка кожного підрозділу. */
    public SalaryFundReport getSalaryFundReport() {
        return StatisticsCalculator.buildSalaryFundReport(getDepartmentStatistics());
    }

    private static void trim(Employee e) {
        e.setLastName(e.getLastName().trim());
        e.setFirstName(e.getFirstName().trim());
        e.setMiddleName(e.getMiddleName() == null || e.getMiddleName().isBlank() ? null : e.getMiddleName().trim());
        e.setPosition(e.getPosition().trim());
        e.setEmail(e.getEmail() == null || e.getEmail().isBlank() ? null : e.getEmail().trim());
    }
}
