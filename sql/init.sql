-- =============================================================
-- Курсова робота, варіант 4. Предметна область: «Підрозділи та працівники»
-- Скрипт створення структури БД та заповнення тестовими даними.
-- Запуск:  psql -U postgres -c "CREATE DATABASE kursach_hr ENCODING 'UTF8'"
--          psql -U postgres -d kursach_hr -f sql/init.sql
-- =============================================================

-- Файл збережено в UTF-8. Явно вказуємо кодування клієнта, інакше psql у консолі
-- Windows прочитає його як WIN1251 і українські літери в БД будуть пошкоджені.
SET client_encoding = 'UTF8';

DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS departments;

CREATE TABLE departments (
    id        SERIAL       PRIMARY KEY,
    name      VARCHAR(100) NOT NULL UNIQUE,
    location  VARCHAR(100),
    phone     VARCHAR(20)
);

CREATE TABLE employees (
    id             SERIAL        PRIMARY KEY,
    last_name      VARCHAR(50)   NOT NULL,
    first_name     VARCHAR(50)   NOT NULL,
    middle_name    VARCHAR(50),
    position       VARCHAR(100)  NOT NULL,
    hire_date      DATE          NOT NULL,
    salary         NUMERIC(10,2) NOT NULL CHECK (salary > 0),
    email          VARCHAR(100)  UNIQUE,
    department_id  INTEGER       NOT NULL
                   REFERENCES departments(id) ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE INDEX idx_employees_department ON employees(department_id);

INSERT INTO departments (name, location, phone) VALUES
    ('Бухгалтерія',              'Корпус А, к. 101', '+380542123401'),
    ('Відділ розробки ПЗ',       'Корпус Б, к. 210', '+380542123402'),
    ('Відділ кадрів',            'Корпус А, к. 105', '+380542123403'),
    ('Відділ маркетингу',        'Корпус В, к. 301', '+380542123404'),
    ('Служба технічної підтримки','Корпус Б, к. 115', '+380542123405'),
    ('Юридичний відділ',         'Корпус А, к. 120', '+380542123406');

INSERT INTO employees (last_name, first_name, middle_name, position, hire_date, salary, email, department_id) VALUES
    ('Коваленко',  'Олена',    'Петрівна',     'Головний бухгалтер',      '2015-03-01', 42000.00, 'kovalenko@company.ua', 1),
    ('Шевчук',     'Ірина',    'Василівна',    'Бухгалтер',               '2019-09-16', 28000.00, 'shevchuk@company.ua',  1),
    ('Бондар',     'Наталія',  'Олегівна',     'Економіст',               '2021-02-01', 26500.00, 'bondar@company.ua',    1),
    ('Мельник',    'Андрій',   'Сергійович',   'Керівник розробки',       '2014-06-10', 85000.00, 'melnyk@company.ua',    2),
    ('Ткаченко',   'Дмитро',   'Олександрович','Senior Java-розробник',   '2017-11-20', 72000.00, 'tkachenko@company.ua', 2),
    ('Кравченко',  'Максим',   'Ігорович',     'Java-розробник',          '2020-04-01', 55000.00, 'kravchenko@company.ua',2),
    ('Олійник',    'Софія',    'Андріївна',    'QA-інженер',              '2021-08-23', 41000.00, 'oliinyk@company.ua',   2),
    ('Поліщук',    'Віталій',  'Романович',    'Frontend-розробник',      '2022-01-10', 48000.00, 'polishchuk@company.ua',2),
    ('Савченко',   'Тарас',    'Миколайович',  'Молодший розробник',      '2024-07-01', 30000.00, 'savchenko@company.ua', 2),
    ('Лисенко',    'Марія',    'Іванівна',     'Начальник відділу кадрів','2016-01-12', 38000.00, 'lysenko@company.ua',   3),
    ('Руденко',    'Юлія',     'Степанівна',   'HR-менеджер',             '2022-05-02', 25000.00, 'rudenko@company.ua',   3),
    ('Мороз',      'Владислав','Петрович',     'Маркетолог',              '2020-10-05', 33000.00, 'moroz@company.ua',     4),
    ('Гончаренко', 'Анна',     'Віталіївна',   'SMM-менеджер',            '2023-03-13', 27000.00, 'honcharenko@company.ua',4),
    ('Кузьменко',  'Олег',     'Анатолійович', 'Інженер підтримки',       '2018-12-03', 29000.00, 'kuzmenko@company.ua',  5),
    ('Павленко',   'Сергій',   'Юрійович',     'Інженер підтримки',       '2023-09-18', 24000.00, 'pavlenko@company.ua',  5),
    ('Захарченко', 'Ігор',     'Леонідович',   'Юрисконсульт',            '2019-04-22', 36000.00, 'zakharchenko@company.ua',6);
