# Resume Description and Interview Preparation

## Resume-ready project description

**Employee Management and Payroll System**
*Technology: Core Java, Java Swing, Java AWT, Java Collections Framework,
File Handling, Serialization, BigDecimal, java.time.*

- Built an offline, role-based desktop application (admin and employee logins
  routed to separate Swing dashboards) covering employee CRUD with duplicate-ID
  prevention and partial, case-insensitive search by ID, name, department and
  designation, plus department management with an in-use deletion guard.
- Implemented attendance management that marks and corrects PRESENT/ABSENT
  days per employee without duplicates and produces monthly reports with
  working-day, present/absent counts and attendance percentages.
- Developed payroll generation with exact BigDecimal arithmetic (HRA 20%,
  DA 10%, travel/medical allowances, PF and professional-tax deductions,
  admin-entered extras, optional attendance-based basic salary), duplicate
  monthly payroll prevention, authorized corrections, salary slip rendering
  and `.txt` export, with full payroll history views.
- Persisted all records permanently using Java Serialization with atomic
  temp-file-plus-move writes and safe recovery of corrupted data files
  (timestamped `.corrupt` backups, no data loss), organized as a layered
  model/repository/service/ui/util architecture and verified with a 61-case
  assertion suite plus six phase regression suites, all passing.

## Two-minute interview explanation

"I built an Employee Management and Payroll System entirely in Core Java with
a Swing desktop interface - no frameworks and no database, because I wanted to
understand every layer myself. The application has two roles. An admin logs
in and manages employees and departments, marks daily attendance, and
generates monthly payroll; an employee logs in and sees only their own
profile, attendance history and salary history. The architecture is layered:
model classes like Employee and Payroll hold validated private fields;
repositories store records in serialized data files; services hold the
business rules, such as duplicate payroll prevention or attendance-based
salary; and the Swing screens only call services. Money is calculated with
BigDecimal, so the salary figures are exact - for a 50,000 basic salary the
system computes HRA of 10,000, DA of 5,000 and a net salary that matches the
formula to the paisa. Storage uses ObjectOutputStream with an atomic write -
data is written to a temp file and then moved over the real file - and if a
file is ever damaged, the system keeps a timestamped backup instead of
deleting the user's data. I tested everything with my own assertion
framework: sixty-one executed cases covering login, CRUD, attendance
correction, payroll numbers and corruption recovery, plus six regression
suites from the phased development - all passing. The project taught me how
validation, layering and exact money handling come together in a real
application."

## Interview questions and beginner-friendly answers

**Overview: what does the project do?**
It is an offline desktop system where admins manage employees, departments,
attendance and payroll, and employees view their own data. Everything is
saved to serialized files, so data survives restarts.

**Why was it developed?**
To replace spreadsheet-based, manual record keeping with one validated,
role-based tool that calculates salaries correctly and never loses data.

**Why Core Java only?**
The goal was to master the fundamentals - OOP, collections, file handling,
serialization, exception handling and Swing - without hiding them behind a
framework. It also keeps the application dependency-free and offline.

**Encapsulation?**
Model fields are private and reachable only through validating setters. For
example, `Employee.setAge` rejects ages outside 18-65 and salary setters
require positive values, so an invalid object can never exist.

**Inheritance?**
`Person` holds the shared name/email/phone fields and their validation;
`Employee` and `Admin` extend it. I only used inheritance where the
"is-a" relationship is real.

**Polymorphism?**
`Employee` and `Payroll` both implement `SalaryCalculable`, so one loop can
print salary parts from either object; `Admin` and `Employee` both implement
`Authenticatable`, so the login service handles both roles through one call.

**Abstraction?**
`Person` is abstract, and interfaces like `Manageable<T>` define what
repositories/services must do. `FileStorageUtil` hides all file mechanics
behind `saveList` and `loadList`, so no repository knows serialization
details.

**Collections used?**
`LinkedHashMap` for keyed stores: employees by ID, attendance by
`employeeId|date` (which prevents duplicate days), payroll by
`employeeId|month` (which prevents duplicate monthly payroll). Streams sort
and filter every table view.

**File handling?**
All persistence goes through `FileStorageUtil`: saving writes the full list
to a `.tmp` file and atomically moves it over the data file; loading returns
an empty list for missing files and renames damaged files to `*.corrupt`
backups. Salary slips are exported as plain text files under `slips/`.

**Serialization?**
Model classes implement `Serializable` with fixed `serialVersionUID`.
Repositories write `List<model>` objects with `ObjectOutputStream` and read
them back with `ObjectInputStream`, validating each element's type while
loading.

**Exception handling?**
One custom checked exception, `EMSException`, carries beginner-friendly
messages from services to Swing dialogs - for example "Employee ID 1001
already exists. Please choose another ID." Invalid input never partially
saves.

**Swing components used?**
`JFrame`, `JPanel`, `JDialog`, `JTable` inside `JScrollPane`, forms built from
`JTextField`/`JPasswordField`/`JComboBox`/`JCheckBox`, `JOptionPane` dialogs,
and `BorderLayout`/`GridLayout`/`CardLayout`/`GridBagLayout`/
`FlowLayout`, launched on the Event Dispatch Thread with
`SwingUtilities.invokeLater`.

**Employee CRUD flow?**
The panel opens `EmployeeFormDialog`, which collects fields; the service
validates and calls the repository; the repository saves the whole employee
list to disk atomically; the panel refreshes the table. Updates never change
the employee ID, and deletion confirms first and also cleans that employee's
attendance and payroll history.

**Attendance calculations?**
The service validates the employee, rejects future dates and dates before
joining, then stores a PRESENT/ABSENT record keyed by employee and date.
Monthly summaries count recorded days (the working days), present days,
absent days and the percentage (present/recorded x 100).

**Payroll calculations?**
Gross = payable basic + HRA (20% of basic) + DA (10%) + other allowances
(travel 1600 + medical 1250 + admin extra). Deductions = PF (12% of basic) +
professional tax 200 + admin extra. Net = gross - deductions. If
attendance-based adjustment is enabled, payable basic =
basic / recorded working days x present days, so one absence is never charged
twice. Everything is BigDecimal rounded HALF_UP to two decimals.

**Challenges faced?**
Getting atomic, corruption-safe persistence right (solved with temp-file
moves and `.corrupt` backups), preventing duplicate monthly payroll without
blocking corrections (solved with an employee+month map key plus a correction
path that keeps the payroll ID), avoiding floating-point money errors (solved
by moving all payroll math to BigDecimal), and making tests repeatable
(solved by running every suite on dedicated test data files).

**Future improvements?**
Salted password hashing, employee password self-service, CSV exports,
leave management feeding attendance, and a payroll approval workflow.
