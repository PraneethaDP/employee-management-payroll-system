# Employee Management and Payroll System - Project Report

Pure Core Java (Java SE) + Java Swing desktop application. This report
describes the implemented and tested system; every result quoted here was
executed with JDK 27 during development.

## 1. Introduction

Companies need one reliable place to keep employee records, daily attendance
and monthly salary calculations. This project delivers that as a single
offline desktop application written only with the standard JDK: a Swing user
interface, a service layer holding the business rules, repositories that
persist every change to serialized data files, and exact BigDecimal money
calculations. The application works without any server, database or internet
connection.

## 2. Problem statement

Employee data lives in spreadsheets, attendance is marked on paper or ad-hoc
sheets, and salaries are calculated manually at month end. This causes data
loss, duplicate records, calculation mistakes and uncontrolled access: any
person with the file can read or change salary data. There is no audit trail
and no separation between administrators and employees.

## 3. Existing system

A manual/spreadsheet setup where records are copied between files, attendance
is summarized by hand, and payroll is computed with formulas that are easy to
break. Corrections overwrite history, there is no role-based access, and
closing a file without saving loses work.

## 4. Proposed system

One desktop application with:

- role-based login (admin/employee) and role-specific screens,
- validated CRUD for employees and departments with permanent storage,
- attendance marking with automatic correction of the same day and monthly
  statistics,
- payroll generation with configurable policy (HRA 20%, DA 10%, travel and
  medical allowances, PF 12% and professional tax) plus admin-entered extras,
  duplicate-month prevention and authorized corrections,
- attendance-based basic salary adjustment when enabled,
- printable and exportable salary slips, and
- atomic serialization storage with safe recovery from damaged files.

## 5. Objectives

Deliver the listed functionality offline with only the JDK, keep a clean
layered architecture suitable for explaining in an interview, apply the four
OOP pillars meaningfully, and prove every feature with executable test
programs rather than claims.

## 6. Scope

In scope: single-office desktop use, admin and employee roles, monthly payroll
cycle, serialized file storage, salary slips as text files.
Out of scope: multi-user concurrency over a network, databases, web or mobile
front ends, statutory payroll formats of any specific country, and leave
management workflows.

## 7. Functional requirements

1. Admin and employee login with validation and masked password entry.
2. Employee add/update/delete/list/search by ID, name, department and
   designation; IDs stay unique and never change on update.
3. Department add/update/delete/search with an assigned-employee count and a
   deletion guard while employees are assigned.
4. Attendance marking (PRESENT/ABSENT) per employee per day, correction
   without duplication, monthly reports, per-employee history, working-day,
   present/absent counts and attendance percentage.
5. Payroll generation per employee per month with duplicate prevention,
   corrections under the same payroll id, negative-input and negative-net
   rejection, history views per employee, per month and company-wide.
6. Salary slip text generation and `.txt` export under `slips/`.
7. Dashboards: admin cards (totals, today's attendance, monthly payroll) and
   employee self-service pages (profile, attendance summary, payroll history).
8. Permanent storage of all records across restarts.

## 8. Non-functional requirements

- Correctness of money: BigDecimal with two-decimal HALF_UP rounding.
- Reliability: atomic writes via temp file + move; damaged files are renamed
  to `*.corrupt` and never deleted.
- Usability: consistent theme, readable tables, friendly error dialogs.
- Performance: startup loads five small files once; every save writes one
  small file - immediate on this data volume.
- Portability: standard Java SE only; runs offline on any machine with a JDK.

## 9. Software and hardware requirements

- Software: Windows/Linux/macOS with JDK 17 or newer (developed and tested
  with JDK 27); no other dependency.
- Hardware: any normal desktop PC (the application uses a few MB of memory
  and stores kilobyte-scale data files).

## 10. System architecture

Five layers communicate in one direction (UI -> service -> repository ->
util storage), and models are shared across layers:

```mermaid
flowchart LR
    subgraph UI[UI layer - ems.ui]
        LF[LoginFrame]
        AD[AdminDashboard / MainDashboard]
        ED[EmployeeDashboard]
        EP[EmployeePanel / EmployeeFormDialog]
        AP[AttendancePanel]
        PP[PayrollPanel]
        DP[DashboardPanel / DepartmentPanel]
        AC[AppContext wiring]
    end
    subgraph SVC[Service layer - ems.service]
        LS[LoginService]
        ES[EmployeeService]
        AS[AttendanceService]
        PSvc[PayrollService]
        DS[DepartmentService]
    end
    subgraph REP[Repository layer - ems.repository]
        ER[EmployeeRepository]
        AR[AttendanceRepository]
        PR[PayrollRepository]
        AdR[AdminRepository]
        DR[DepartmentRepository]
    end
    subgraph UT[Utility layer - ems.util]
        FSU[FileStorageUtil]
        VAL[ValidationUtil]
        SAL[SalaryCalculator]
    end
    subgraph MOD[Model layer - ems.model]
        M1[Person/Employee/Admin]
        M2[Attendance/AttendanceSummary]
        M3[Payroll/SalarySlip]
        M4[Department/UserSession]
    end
    subgraph FILES[Data folder]
        F1[(employees.dat)]
        F2[(attendance.dat)]
        F3[(payroll.dat)]
        F4[(admin.dat)]
        F5[(departments.dat)]
    end
    LF --> LS
    AD --> DP
    DP --> ES
    DP --> AS
    DP --> PSvc
    EP --> ES
    AP --> AS
    PP --> PSvc
    ED --> ES
    ED --> AS
    ED --> PSvc
    LS --> AdR
    LS --> ES
    ES --> ER
    AS --> AR
    AS --> ES
    PSvc --> PR
    PSvc --> AS
    PSvc --> ES
    DS --> DR
    DS --> ES
    ER --> FSU
    AR --> FSU
    PR --> FSU
    AdR --> FSU
    DR --> FSU
    SVC --> VAL
    SVC --> SAL
    MOD -. shared by all layers .-> SVC
    FSU --> F1
    FSU --> F2
    FSU --> F3
    FSU --> F4
    FSU --> F5
```

Startup order (`ems.Main`): create/verify the data files, load every
repository, build the wired services once inside `AppContext.production()`,
print the startup summary, then open `LoginFrame` on the Event Dispatch
Thread. Panels implement a `Refreshable` contract, so switching a sidebar
page reloads live data from the services.

## 11. Module descriptions

- **Login module**: `LoginFrame` collects credentials (password masked),
  `LoginService` validates them against `AdminRepository` and employee
  accounts through `EmployeeService`, and returns a `UserSession` that the
  GUI routes to the correct dashboard. Wrong user and wrong password produce
  the same message, so nothing is leaked.
- **Employee module**: `EmployeePanel` + `EmployeeFormDialog` call
  `EmployeeService.addEmployee/updateEmployee/deleteEmployee/search...`.
  Validation lives in model setters backed by `ValidationUtil`; IDs are
  generated or chosen once and never mutated; deletion also removes that
  employee's attendance and payroll history to keep stores consistent.
- **Department module**: `DepartmentPanel` uses `DepartmentService`, which
  seeds five standard departments into `departments.dat` once and then treats
  the file as the source of truth. Deletion is blocked while employees are
  assigned.
- **Attendance module**: `AttendancePanel` marks PRESENT/ABSENT through
  `AttendanceService.markAttendance`, which validates employee existence and
  the date (not future, not before joining). The repository keys records by
  `employeeId|date`, so re-marking corrects the day. Monthly reports and
  summaries come from `AttendanceSummary` objects.
- **Payroll module**: `PayrollPanel` drives `PayrollService.generatePayroll`
  / `correctPayroll` with optional admin extras and an attendance-based flag.
  Components are computed in BigDecimal by `SalaryCalculator`; the repository
  blocks duplicate employee+month records; slips render via
  `SalarySlip.generateSlipText` and export through
  `PayrollService.exportSalarySlip`.
- **Dashboards**: admin cards and the recent-registrations table read live
  service counts; employee pages are scoped to the session's employee id.

## 12. OOP concepts used

- Encapsulation: private validated fields everywhere (`Employee.setAge`
  rejects 15 with a clear message; salary setters require positive values).
- Inheritance: `Person` -> `Employee`, `Person` -> `Admin` (shared contact
  fields and validation only).
- Polymorphism: one loop over `List<SalaryCalculable>` handles an
  `Employee` and a `Payroll`; one `Authenticatable.authenticate` call handles
  both login roles.
- Abstraction: abstract `Person`; interfaces `SalaryCalculable`,
  `Authenticatable`, `Manageable<T>`; repositories expose intent (`save`,
  `update`, `deleteById`) instead of file details.
- Constructors: every model builds a fully valid object or throws.
- Collections and streams: maps for keyed stores, streams for sorted,
  filtered views (`findAll`, `findByMonth`, `searchEmployeesByName`).

## 13. File storage implementation (no database)

`FileStorageUtil` is the only class touching `ObjectInputStream` /
`ObjectOutputStream`. Each repository owns one file:

- `data/employees.dat` - the employee list; loaded into a map keyed by
  employee id; rewritten atomically after every add/update/delete.
- `data/attendance.dat` - attendance records keyed by `employeeId|date`,
  giving duplicate-day protection and one-step date lookups.
- `data/payroll.dat` - payroll records keyed by `employeeId|yyyy-MM`,
  giving duplicate-month payroll protection and correction support.
- `data/admin.dat` - admin accounts; seeded once with the default admin when
  the file is missing or empty, never forced over existing data.
- `data/departments.dat` - the department catalog; seeded once with the five
  standard departments, then file-driven.

Save path: repository mutation -> build the full sorted list ->
`saveList(file, list)` writes the complete list to `<file>.tmp` and then
atomically moves it over the real file. Load path: constructor ->
`loadList(file, expectedType)` returns an empty list for a missing file,
renames damaged files to `<name>.<timestamp>.corrupt` (data preserved) and
continues with an empty store plus a printed warning. Element types are
checked while loading, so incompatible content is treated as corruption
instead of crashing later. Exports additionally write salary slips as plain
text under `slips/SalarySlip_<employeeId>_<yyyy-MM>.txt`.

## 14. Testing methodology

Assertion-based suites without JUnit: `TestRecorder` records id, module,
scenario, expected and actual outcome for each executed case and writes
`docs/TestReport.txt`. Phase-specific demo programs (Phases 2-8) repeat the
same service calls the GUI uses, including persistence checks that drop all
repository objects and reload from disk. Negative tests assert that invalid
input is rejected with a readable `EMSException`. Interactive GUI checks are
documented as a manual script because this development environment cannot
render Swing windows.

## 15. Results

- Compilation: `javac -Xlint:all` exits with code 0 (only accepted Swing
  constructor lint notes remain).
- Phase 9 suite: 61 executed cases, 61 passed, 0 failed - login/access 10,
  employee 15, attendance 12, payroll 15 (exact BigDecimal literals such as
  HRA 10000.00, gross 67850.00, net 61650.00, attendance-based payable
  33333.33), storage 9 including the corrupted-file backup case.
- Phase regressions: Phase 3 32/32, Phase 4 25/25, Phase 5 30/30, Phase 6
  46/46, Phase 7 smoke 25/25, Phase 8 end-to-end workflow 31/31; Phase 2
  model demo completes successfully.
- Persistence: add/update/delete operations survive simulated restarts in
  every suite that tests them; the startup summary reports each store's
  loaded record count.

## 16. Limitations

1. Interactive screen-by-screen GUI clicks were performed manually via the
   documented script, not by an automated UI driver.
2. Credentials are stored as plain strings inside the serialized data files
   (masked in the UI, never printed); hashing is a future enhancement.
3. Every mutation rewrites its whole data file (atomically) - correct for this
   scale, not a database-grade engine.
4. Deleting an employee removes that employee's attendance and payroll
   records to keep stores consistent; previously exported slip files remain
   as archives.
5. Single desktop user at a time; no concurrency or network access.

## 17. Future enhancements

- Salted password hashing with `java.security.MessageDigest`.
- Employee password self-service and admin password rotation screens.
- CSV/table exports and printable month-end payroll registers.
- Leave management feeding the attendance percentage.
- Payroll approval workflow and monthly slip archiving.
- Optional JDBC-backed storage behind the same repository interfaces if the
  project ever outgrows files.

## 18. Conclusion

The Employee Management and Payroll System delivers the full requested
feature set - role-based login, employee/department/attendance/payroll
management, dashboards, salary slips and permanent storage - using nothing
beyond Core Java and Swing. Layered architecture keeps Swing code free of
business rules, BigDecimal keeps every rupee exact, atomic serialization
keeps data safe, and 61 executed assertion cases plus six regression suites
demonstrate the behavior rather than describe it. The code base is small
enough to explain end to end in an interview and structured to extend
safely.
