# Kursach_Mudryi — «Облік підрозділів та працівників»

Курсова робота з дисципліни «Об'єктно-орієнтоване програмування на мові Java», **варіант 4**.
Виконав: Мудрий Ярослав Валерійович, група ІН-43-5, СумДУ, 2026.

Desktop-застосунок на **Java 21 + JavaFX** для роботи з базою даних **PostgreSQL** через **JDBC**
(усі параметризовані запити — `PreparedStatement`).

## Функціональність

| Рівень | Що реалізовано |
|---|---|
| Базовий (60) | підключення до PostgreSQL з логіном і паролем; перегляд, додавання, редагування, видалення підрозділів і працівників; перевірка введених даних; обробка винятків з інформуванням користувача |
| до 75 | список підрозділів із кількістю працівників; вибір підрозділу для перегляду його працівників; сортування підрозділів за кількістю працівників (↓ / ↑) |
| до 85 | переведення **всіх** працівників вибраного підрозділу до іншого (одна транзакція); загальний фонд заробітної плати за всіма підрозділами та частка кожного підрозділу (таблиця + кругова діаграма) |
| до 100 | експорт даних про підрозділи та працівників у JSON-файл; імпорт з JSON-файла (валідація всіх записів, транзакція з відкатом при помилці, оновлення наявних записів без дублікатів) |
| додатково | пошук працівників за прізвищем; 27 автотестів JUnit 5 (з них 9 інтеграційних на реальній БД) |

## Структура

```
sql/init.sql                      — створення таблиць departments, employees + тестові дані
src/main/java/ua/sumdu/mudryi/
  App, Launcher                   — запуск JavaFX
  ui/        — LoginView, MainView, DepartmentsTab, EmployeesTab, SalaryFundTab, діалоги
  service/   — HrService, JsonExchangeService, StatisticsCalculator, Validator
  db/        — ConnectionManager, DepartmentDao, EmployeeDao (JDBC)
  model/     — Department, Employee, DepartmentStatistics, SalaryFundReport, DataPackage, ImportResult
  exception/ — AppException, ValidationException, DataAccessException, BusinessRuleException
src/test/java/...                 — JUnit-тести; tools/ — генератори скріншотів і діаграм для звіту
docs/                             — пояснювальна записка, презентація, діаграми, скріншоти, приклади JSON
```

## Запуск

1. Створити БД і заповнити її:
   ```
   psql -U postgres -c "CREATE DATABASE kursach_hr ENCODING 'UTF8'"
   psql -U postgres -d kursach_hr -f sql/init.sql
   ```
2. Запустити застосунок:
   ```
   mvn javafx:run
   ```
   або зібрати jar: `mvn package` → `java -jar target/kursach-mudryi.jar`

   **Без термінала (Windows):** один раз запустити `build-exe.bat` (подвійним кліком).
   Він збирає `dist\KursachHR\KursachHR.exe` з вбудованою Java (jpackage) і створює
   на робочому столі ярлик «Облік підрозділів». Далі програма запускається з ярлика.
3. У вікні входу вказати сервер, порт, назву БД (`kursach_hr`), логін і пароль користувача PostgreSQL.

## Тести

```
mvn test
```
Інтеграційні тести з БД вмикаються змінними середовища
`KURSACH_DB_PASSWORD` (обов'язково), `KURSACH_DB_PORT`, `KURSACH_DB_NAME`, `KURSACH_DB_USER`.

## Формат JSON

```json
{
  "exportedAt": "2026-12-01T14:00:00",
  "departments": [ { "name": "Відділ логістики", "location": "Склад №2", "phone": "+380542123410" } ],
  "employees": [ { "lastName": "Литвиненко", "firstName": "Роман", "middleName": "Вікторович",
                   "position": "Логіст", "hireDate": "2018-05-14", "salary": 39000.00,
                   "email": "lytvynenko@company.ua", "departmentName": "Відділ логістики" } ]
}
```
Зв'язок працівника з підрозділом задається назвою підрозділу, тому файл можна імпортувати в іншу БД.
Приклади: `docs/examples/`.
