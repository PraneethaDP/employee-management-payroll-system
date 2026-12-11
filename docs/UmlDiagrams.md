# UML and Architecture Diagrams (Mermaid)

Every diagram below reflects the implemented source code in `src/ems`.
Class names, method names and layer calls match the files that compile and
pass the test suites.

## 1. Application architecture diagram

The same layered view as the project report, showing the allowed direction of
calls: UI -> services -> repositories -> FileStorageUtil -> data files.

```mermaid
flowchart TB
    Main[ems.Main - startup and EDT launch] --> AC[ui.AppContext - one wiring]
    AC --> REP[Repositories load their .dat files]
    AC --> SVC[Services built and cross-linked]
    Main --> LF[ui.LoginFrame]
    LF -->|role session| AdminDash[ui.AdminDashboard]
    LF -->|role session| EmpDash[ui.EmployeeDashboard]
    AdminDash --> Panels[EmployeePanel / AttendancePanel / PayrollPanel / DepartmentPanel / DashboardPanel]
    EmpDash --> SelfPages[ProfilePanel / MyAttendancePanel / MyPayrollPanel]
    Panels --> SVC
    SelfPages --> SVC
    SVC --> REP
    REP --> FSU[util.FileStorageUtil - atomic saveList/loadList]
    FSU --> Files[(data/*.dat + slips/*.txt)]
```

## 2. Use case diagram (actor overview)

```mermaid
flowchart LR
    subgraph Actors
        A((Admin))
        E((Employee))
    end
    subgraph System[Employee Management and Payroll System]
        UC1(Login with username and password)
        UC2(Manage employees: add / update / delete / list)
        UC3(Search employees by ID, name, department, designation)
        UC4(Manage departments)
        UC5(Mark and correct attendance)
        UC6(View monthly attendance reports and percentages)
        UC7(Generate or correct monthly payroll)
        UC8(View payroll history)
        UC9(Generate and export salary slips)
        UC10(View own profile)
        UC11(View own attendance and percentage)
        UC12(View own payroll history and latest slip)
        UC13(View dashboard statistics)
    end
    A --> UC1
    A --> UC2
    A --> UC3
    A --> UC4
    A --> UC5
    A --> UC6
    A --> UC7
    A --> UC8
    A --> UC9
    A --> UC13
    E --> UC1
    E --> UC10
    E --> UC11
    E --> UC12
```

## 3. Class diagram

Only the important fields/methods are shown; `serialVersionUID` and simple
getters are omitted for readability.

```mermaid
classDiagram
    class Person {
        <<abstract>>
        -String name
        -String email
        -String phone
        +getRole() String*
        +setName(String) final
        +setEmail(String) final
        +setPhone(String) final
    }
    class Employee {
        -int employeeId
        -int age
        -Department department
        -String designation
        -double basicSalary
        -LocalDate joiningDate
        -String username
        -String password
        +basicSalaryAsMoney() BigDecimal
        +hasNamePart(String) boolean
    }
    class Admin {
        -int adminId
        -String username
        -String password
        +authenticate(String,String) boolean
    }
    class Attendance {
        -int attendanceId
        -int employeeId
        -LocalDate date
        -Status status
        +isPresent() boolean
    }
    class AttendanceSummary {
        -int recordedDays
        -int presentDays
        -int absentDays
        +getAttendancePercentage() double
    }
    class Payroll {
        -BigDecimal basicSalary
        -BigDecimal hra
        -BigDecimal da
        -BigDecimal otherAllowances
        -BigDecimal deductions
        -BigDecimal payableBasicSalary
        -BigDecimal grossSalary
        -BigDecimal netSalary
        -YearMonth payrollMonth
        -boolean attendanceAdjusted
    }
    class SalarySlip {
        -Employee employee
        -Payroll payroll
        +generateSlipText() String
    }
    class Department {
        -int departmentId
        -String name
        -String description
    }
    class UserSession {
        +Role role
        +employeeId() int
        +getDisplayName() String
    }
    class SalaryCalculable {
        <<interface>>
        +calculateAllowances() BigDecimal
        +calculateDeductions() BigDecimal
        +calculateNetSalary() BigDecimal
    }
    class Authenticatable {
        <<interface>>
        +authenticate(String,String) boolean
        +getUsername() String
    }
    class Manageable~T~ {
        <<interface>>
        +add(T)
        +update(T)
        +delete(String)
        +findById(String) Optional
        +findByName(String) List
        +findAll() List
    }
    class EmployeeRepository {
        -Map employeesById
        +save(Employee)
        +update(Employee)
        +deleteById(int) Employee
        +findByName(String) List
    }
    class AttendanceRepository {
        -Map byEmployeeAndDate
        +mark(int, LocalDate, Status) Attendance
        +findByEmployeeAndMonth(int, YearMonth) List
        +findByDate(LocalDate) List
        +deleteByEmployee(int) int
    }
    class PayrollRepository {
        -Map byEmployeeAndMonth
        +save(Payroll)
        +update(Payroll)
        +findByEmployee(int) List
        +findByMonth(YearMonth) List
        +deleteByEmployee(int) int
    }
    class AdminRepository {
        +authenticate(String,String) Admin
        +save(Admin) Admin
        +update(Admin)
        +count() int
    }
    class DepartmentRepository {
        +add(String,String) Department
        +update(Department)
        +delete(int, List)
    }
    class EmployeeService {
        +addEmployee(...) Employee
        +updateEmployee(...) Employee
        +deleteEmployee(int) Employee
        +searchEmployeesByName(String) List
        +countByDepartment() Map
    }
    class AttendanceService {
        +markAttendance(int, LocalDate, Status) Attendance
        +getMonthlyAttendance(int, YearMonth) List
        +getAttendanceSummary(int, YearMonth) AttendanceSummary
        +getMonthlySummaries(YearMonth) List
    }
    class PayrollService {
        +generatePayroll(...) Payroll
        +correctPayroll(...) Payroll
        +calculateGrossSalary(Payroll) BigDecimal
        +calculateNetSalary(Payroll) BigDecimal
        +calculateAttendanceBasedSalary(...) BigDecimal
        +generateSalarySlip(int,int,int) SalarySlip
        +exportSalarySlip(SalarySlip) Path
    }
    class DepartmentService {
        +addDepartment(String,String) Department
        +updateDepartment(int,String,String) Department
        +deleteDepartment(int) Department
        +searchDepartments(String) List
    }
    class LoginService {
        +login(String,String) UserSession
    }
    class FileStorageUtil {
        +saveList(Path, List) void
        +loadList(Path, Class) List
        +ensureAppDataFiles() void
    }
    class ValidationUtil {
        <<utility>>
    }
    class SalaryCalculator {
        <<utility>>
        +calculateHra(BigDecimal) BigDecimal
        +calculateDa(BigDecimal) BigDecimal
        +standardDeductions(BigDecimal) BigDecimal
    }
    Person <|-- Employee
    Person <|-- Admin
    SalaryCalculable <|.. Employee
    SalaryCalculable <|.. Payroll
    Authenticatable <|.. Employee
    Authenticatable <|.. Admin
    Manageable <|.. EmployeeService
    Manageable <|.. EmployeeRepository
    Employee "1" --> "1" Department : department
    SalarySlip --> Employee
    SalarySlip --> Payroll
    Attendance "0..*" --> "1" Employee : employeeId
    Payroll "0..*" --> "1" Employee : employeeId
    AttendanceSummary ..> Attendance : counts
    UserSession ..> Admin : admin session
    UserSession ..> Employee : employee session
    EmployeeService --> EmployeeRepository : uses
    EmployeeService --> AttendanceRepository : deletion cleanup
    EmployeeService --> PayrollRepository : deletion cleanup
    AttendanceService --> AttendanceRepository : uses
    AttendanceService --> EmployeeService : validates employee
    PayrollService --> PayrollRepository : uses
    PayrollService --> EmployeeService : reads salary data
    PayrollService --> AttendanceService : attendance summary
    DepartmentService --> DepartmentRepository : uses
    DepartmentService --> EmployeeService : in-use guard
    LoginService --> AdminRepository : admin login
    LoginService --> EmployeeService : employee login
    EmployeeRepository ..> FileStorageUtil : employees.dat
    AttendanceRepository ..> FileStorageUtil : attendance.dat
    PayrollRepository ..> FileStorageUtil : payroll.dat
    AdminRepository ..> FileStorageUtil : admin.dat
    DepartmentRepository ..> FileStorageUtil : departments.dat
    EmployeeService ..> ValidationUtil : validates input
    PayrollService ..> SalaryCalculator : salary policy
```

## 4. Activity diagram - payroll generation (admin)

```mermaid
flowchart TD
    S([Admin opens Payroll Management]) --> In[Enter employee ID, month, year, optional extra allowance and deduction, attendance-based checkbox]
    In --> V{Valid employee ID and month?}
    V -- No --> Err[Show friendly EMSException dialog] --> In
    V -- Yes --> Dup{Payroll already exists for employee + month?}
    Dup -- Yes --> Err2[Duplicate payroll message - suggest correction] --> In
    Dup -- No --> Att{Attendance-based selected?}
    Att -- Yes --> Att0{Attendance recorded for that month?}
    Att0 -- No --> Err3[Clear message: no attendance recorded] --> In
    Att0 -- Yes --> CalcAdj[Payable basic = basic / working days x present days]
    Att -- No --> CalcFull[Payable basic = full basic salary]
    CalcAdj --> Comp
    CalcFull --> Comp[BigDecimal components: HRA 20%, DA 10%, other allowances, PF + professional tax + extras]
    Comp --> Net[Net = payable basic + allowances - deductions]
    Net --> Neg{Net salary negative?}
    Neg -- Yes --> Err4[Reject with explanation - nothing saved] --> In
    Neg -- No --> Save[Build Payroll record and save to payroll.dat atomically]
    Save --> T[Refresh history table]
    T --> Slip{Generate or export slip?}
    Slip -- No --> E([Done])
    Slip -- Yes --> Gen[Build SalarySlip from employee + payroll]
    Gen --> ShowOrWrite[Show slip dialog and/or write slips/SalarySlip_id_month.txt]
    ShowOrWrite --> E
```

## 5. Sequence diagram - login to payroll generation and persistence

```mermaid
sequenceDiagram
    actor Admin
    participant LF as ui.LoginFrame
    participant LS as service.LoginService
    participant AdR as AdminRepository
    participant ER as EmployeeRepository
    participant FS as util.FileStorageUtil
    participant AD as ui.AdminDashboard
    participant PP as ui.PayrollPanel
    participant PS as PayrollService
    participant PR as PayrollRepository
    Admin->>LF: enter username/password, click Login
    LF->>LS: login(username, password)
    LS->>AdR: authenticate(username, password)
    AdR-->>LS: Admin (or null)
    LS-->>LF: UserSession(ADMIN)
    LF->>AD: open AdminDashboard
    Admin->>PP: open Payroll Management, fill form
    PP->>PS: generatePayroll(employeeId, year, month, extras, adjusted)
    PS->>ER: (via EmployeeService) getEmployeeById(id)
    ER-->>PS: Employee with basic salary
    PS->>PS: AttendanceService.getAttendanceSummary(id, month)
    PS->>PR: save(new Payroll(BigDecimal components))
    PR->>FS: saveList(payroll.dat, all records) via .tmp + atomic move
    FS-->>PR: saved
    PR-->>PS: stored payroll
    PS-->>PP: Payroll (net salary BigDecimal)
    PP-->>Admin: success dialog + refreshed history table
    Admin->>PP: click Generate/Export Salary Slip
    PP->>PS: generateSalarySlip / exportSalarySlip
    PS-->>PP: SalarySlip text / exported file path
    PP-->>Admin: slip dialog or exported file confirmation
```
