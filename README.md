# Employee Management and Payroll System (Core Java, Java Swing)

A complete, offline desktop application for managing employees, attendance and
monthly payroll, developed **entirely using Core Java (Java SE) and Java
Swing**. There is no Spring, no database, no web technology and no external
library or framework anywhere in the project - the whole application runs with
just a JDK.

## Project overview

The application provides a role-based desktop tool for a small company:
administrators register employees, manage departments, mark daily attendance,
generate monthly payroll with allowances and deductions, and print or export
salary slips. Employees log in with their own account and see their profile,
attendance history and salary history. All data is stored permanently on disk
using Java Serialization and file handling, so nothing is lost when the
application closes.

## Problem statement

Small organizations track employee records, attendance and salary
calculations in disconnected spreadsheets. Manual salary calculation is slow
and error-prone, attendance is hard to audit, and there is no controlled
access between administrator and employee users. This project replaces that
manual process with one offline desktop application that enforces
validation, role-based access and permanent storage.

## Project objectives

- Provide role-based login for administrators and employees.
- Manage employees end to end: add, update, delete, list and search by ID,
  name, department or designation.
- Manage the company department catalog safely.
- Mark and correct daily attendance and produce monthly attendance reports
  with percentages and working-day counts.
- Calculate monthly payroll with HRA, DA, other allowances, deductions and
  net salary using exact BigDecimal arithmetic, with an optional
  attendance-based basic salary adjustment.
- Generate, display and export text salary slips, and keep payroll history.
- Persist every record permanently with Java Serialization and atomic file
  writes, with safe handling of missing or corrupted data files.

## Key features

- Login window with masked password field and role-based routing (admin and
  employee dashboards).
- Admin dashboard cards: total employees, total departments, present/absent
  counts for today, payroll records and net salary paid this month, plus a
  recent-registrations table.
- Employee management screen with a form dialog, eight-column table,
  confirmation dialogs before deletion, and partial, case-insensitive search.
- Attendance screen with PRESENT/ABSENT marking, same-day correction, month
  reports, per-employee views and statistics summaries.
- Payroll screen with generation, authorized correction, duplicate-month
  prevention, history table, salary slip viewer and `.txt` slip export.
- Department screen with CRUD, search and an assigned-employee count, guarding
  deletion of departments still in use.
- Employee self-service dashboard: profile, attendance summary and
  percentage, payroll history, latest slip view/export.
- Serialization storage in five data files with atomic saves and automatic
  `.corrupt` backups of damaged files (user data is never silently deleted).

## Technology stack

- Language: Java SE (compiled and tested with JDK 27)
- GUI: Java Swing with AWT event handling and layout managers
- Data: Java Collections Framework, Java file handling (`java.nio.file`),
  Java Serialization (`ObjectInputStream` / `ObjectOutputStream`)
- Money: `java.math.BigDecimal` (two-decimal HALF_UP rounding)
- Dates: `java.time` (LocalDate, YearMonth)
- Build: plain `javac`/`java` through the provided `.bat` scripts

## Core Java concepts used

- **Encapsulation**: private fields with validating getters/setters across all
  model classes (e.g. `Employee` rejects invalid age, email, phone, salary).
- **Inheritance**: `Person` (name/email/phone validation) is extended by
  `Employee` and `Admin` only where the relationship is real.
- **Polymorphism**: `SalaryCalculable` is implemented by both `Employee`
  (planned salary parts) and `Payroll` (paid figures); `Authenticatable` is
  implemented by both `Admin` and `Employee` for one login flow.
- **Abstraction**: `Person` is abstract; `Manageable<T>` defines the CRUD
  vocabulary implemented by repositories/services; `FileStorageUtil` hides all
  file mechanics behind `saveList`/`loadList`.
- **Interfaces and method overriding**: `toString`, `getRole`, `equals`,
  interface methods and validation setters override or implement contracts.
- **Collections**: `LinkedHashMap` stores keyed by employee id, attendance
  `employeeId|date`, and payroll `employeeId|month`, giving duplicate
  protection and one-step lookups; streams sort and filter all views.
- **Exception handling**: one custom checked exception (`EMSException`)
  carries beginner-friendly messages from models/services to Swing dialogs.
- **Generics**: `Manageable<T>` and typed `loadList(file, expectedType)`.

## Application architecture

Five layers, each with a single responsibility:

- `model` - data classes and interfaces (`Employee`, `Admin`, `Person`,
  `Attendance`, `AttendanceSummary`, `Payroll`, `SalarySlip`, `Department`,
  `UserSession`, `SalaryCalculable`, `Authenticatable`, `Manageable`).
- `repository` - persisted stores (`EmployeeRepository`, `AttendanceRepository`,
  `PayrollRepository`, `AdminRepository`, `DepartmentRepository`), each loading
  its data file at startup and saving atomically on every mutation.
- `service` - business rules (`EmployeeService`, `AttendanceService`,
  `PayrollService`, `DepartmentService`, `LoginService`).
- `ui` - Swing screens (`LoginFrame`, `MainDashboard`, `AdminDashboard`,
  `EmployeeDashboard`, `DashboardPanel`, `EmployeePanel`,
  `EmployeeFormDialog`, `AttendancePanel`, `PayrollPanel`,
  `DepartmentPanel`, `Theme`, `UiUtil`, `AppContext`).
- `util` - shared helpers (`FileStorageUtil`, `ValidationUtil`,
  `SalaryCalculator`, `CompanyDepartments`, `AppConstants`, `EMSException`).

Communication flows one way: UI panels call services only; services call
repositories and other services; repositories call `FileStorageUtil`; models
are shared by everyone and contain no storage or Swing code. Full details and
diagrams: `docs/ProjectReport.md` and `docs/UmlDiagrams.md`.

## Project folder structure

```
Employee-Management-System/
├── src/ems/
│   ├── model/          data classes and interfaces
│   ├── repository/     persisted stores (serialization)
│   ├── service/        business logic
│   ├── ui/             Swing screens and application wiring (AppContext)
│   ├── util/           validation, salary policy, file storage, constants
│   ├── Main.java       application entry point
│   └── Phase2..8*.java phase test/demo programs (console)
│   └── test/           Phase 9 assertion-based test suite
├── docs/               project report, UML diagrams, testing report,
│                       phase log and the generated TestReport.txt
├── screenshots/        application screenshots (see screenshots/README.md)
├── data/               runtime data files (created at runtime, git-ignored)
├── slips/              exported salary slips (created at runtime, git-ignored)
├── compile.bat         compiles all sources into out/
├── run.bat             compiles if needed and starts the desktop application
└── demo.bat            runs every phase suite including the Phase 9 tests
```

## Installation instructions

1. Install a JDK (17 or newer; the scripts default to the installed JDK 27 at
   `C:\Program Files\Java\jdk-27.0.1.1` - edit the `JAVA_HOME` line inside
   the `.bat` files if your JDK lives elsewhere).
2. Verify with `java -version` (not required for the `.bat` scripts, which
   set the path themselves).
3. No other software, server, database or internet connection is needed.

## How to compile and run

- **Desktop application**: double-click `run.bat`. It compiles when needed,
  prints the startup data-load summary in the console and opens the login
  window.
- **Compile only**: run `compile.bat`; classes land in `out/`.
- **All automated tests**: run `demo.bat`; it executes the Phase 2-8 suites and
  the Phase 9 assertion suite, which also rewrites `docs/TestReport.txt`.
- **Single test suite**: `java -cp out ems.test.TestRunner`.

## Default login

Created automatically on first start (change them after first login):

- Admin: username `admin`, password `admin123`
- Employee: username `e<employeeId>`, password `emp123`
  (e.g. employee 1001 logs in as `e1001`)

## Screenshots

See the `screenshots/` folder. The capture checklist and exact file names for
the login page, both dashboards and every management page are documented in
`screenshots/README.md`; screenshots are taken from the real running
application with `run.bat`.

## Testing

- Phase 9 suite: **61 executed cases, 61 passed, 0 failed** (login/access 10,
  employee 15, attendance 12, payroll 15, storage 9). Row-by-row results:
  `docs/TestReport.txt`; methodology and honest limitations:
  `docs/TestingReport.md`.
- Regression suites from Phases 2-8 all pass (32/32, 25/25, 30/30, 46/46,
  25/25, 31/31 plus the Phase 2 model demo).
- Interactive GUI verification steps (login, CRUD, dialogs, slip export,
  restart persistence) are listed in `docs/TestingReport.md`.

## Future enhancements

- Hash stored credentials (salted SHA-256 via `java.security`).
- Employee self-service password change screen and admin password rotation.
- CSV export of employee, attendance and payroll tables.
- Payslip archiving per month and a payroll approval workflow.
- Optional unit tests for edge-case salary policy changes.

## Author

`<Your Name>` - fresher software developer. Replace this line with your
name, email and GitHub profile link before publishing.
