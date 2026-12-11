# Testing Report - Employee Management and Payroll System

All results below were actually executed with JDK 27
(`C:\Program Files\Java\jdk-27.0.1.1`). The row-by-row evidence for the
Phase 9 suite is regenerated into `docs/TestReport.txt` every time
`java -cp out ems.test.TestRunner` runs; the numbers quoted here come from
the latest execution in this workspace.

## 1. Executed suites and totals

| Suite | Command | Cases | Passed | Failed |
|---|---|---|---|---|
| Login and access control | part of TestRunner | 10 | 10 | 0 |
| Employee management | part of TestRunner | 15 | 15 | 0 |
| Attendance management | part of TestRunner | 12 | 12 | 0 |
| Payroll (BigDecimal) | part of TestRunner | 15 | 15 | 0 |
| File storage and corruption safety | part of TestRunner | 9 | 9 | 0 |
| Phase 3 employee CRUD/search demo | `ems.Phase3Demo` | 32 | 32 | 0 |
| Phase 4 persistence demo | `ems.Phase4Demo` | 25 | 25 | 0 |
| Phase 5 attendance demo | `ems.Phase5Demo` | 30 | 30 | 0 |
| Phase 6 payroll demo | `ems.Phase6Demo` | 46 | 46 | 0 |
| Phase 7 GUI backend smoke | `ems.Phase7Smoke` | 25 | 25 | 0 |
| Phase 8 end-to-end workflow | `ems.Phase8Workflow` | 31 | 31 | 0 |

The Phase 2 model demo (`ems.Phase2Demo`) also completes successfully; it
prints its checks instead of counting them.

## 2. Phase 9 case register (executed)

Each case prints `PASS`/`FAIL` with its id while running; the same rows with
scenario, expected output and actual output (including the exact
`EMSException` messages observed) are written to `docs/TestReport.txt`.

Login: TC-LG-01 valid admin login; TC-LG-02 invalid admin password;
TC-LG-03 valid employee login; TC-LG-04 invalid employee login;
TC-LG-05 empty username; TC-LG-06 empty password; TC-LG-07/08/09 role
separation on the session object; TC-LG-10 stateless re-login after logout.

Employee: TC-EMP-01 add; TC-EMP-02 duplicate ID rejected; TC-EMP-03 missing
name; TC-EMP-04 invalid email; TC-EMP-05 invalid phone; TC-EMP-06 negative
salary; TC-EMP-07 list view; TC-EMP-08 search by ID; TC-EMP-09 partial
uppercase name search; TC-EMP-10 update; TC-EMP-11 delete; TC-EMP-12/13
nonexistent ID search/delete rejected; TC-EMP-14 no-match search;
TC-EMP-15 store consistency.

Attendance: TC-ATT-01 PRESENT marking; TC-ATT-02 ABSENT marking; TC-ATT-03
nonexistent employee; TC-ATT-04 same-date correction without duplication;
TC-ATT-05 status update; TC-ATT-06 individual history; TC-ATT-07 monthly
view; TC-ATT-08 percentage (75.00%); TC-ATT-09 future date; TC-ATT-10 date
before joining; TC-ATT-11/12 restart persistence.

Payroll: TC-PAY-01 generation for existing employee; TC-PAY-02 nonexistent
employee; TC-PAY-03 HRA exactly 10000.00; TC-PAY-04 DA exactly 5000.00;
TC-PAY-05 gross exactly 67850.00; TC-PAY-06 net exactly 61650.00; TC-PAY-07
negative deduction rejected; TC-PAY-08 negative allowance rejected; TC-PAY-09
duplicate monthly payroll prevented; TC-PAY-10 slip text content; TC-PAY-11
slip export file content; TC-PAY-12 history views; TC-PAY-13
attendance-based payable basic exactly 33333.33; TC-PAY-14 adjusted net =
gross - deductions; TC-PAY-15 restart persistence.

Storage: TC-FS-01 first launch with missing files; TC-FS-02 missing-file
load; TC-FS-03 empty-file load with default admin seeding; TC-FS-04 save
persists; TC-FS-05 update persists; TC-FS-06 delete persists; TC-FS-07
restart reload; TC-FS-08 corrupted file handled by renaming to `*.corrupt`
and continuing empty (nothing destroyed); TC-FS-09 production context loads
all five stores for `ems.Main`.

## 3. Manual GUI verification script (requires a display)

Run `run.bat`, then:

1. Login: wrong password (expect "Invalid username or password."), then
   `admin/admin123` (expect admin dashboard cards).
2. Employee Management: Add (empty fields once for validation messages, then
   a real employee), Update (ID locked), Search by name/ID/department/
   designation, View Employees, Delete with confirmation.
3. Attendance Management: mark PRESENT today, re-mark the same day ABSENT
   (correction, no duplicate), View Employee Records, monthly report with
   statistics dialog.
4. Payroll Management: generate payroll for the current month, try the same
   month again (duplicate message), correct it, view history, generate and
   export the slip (open `slips\SalarySlip_<id>_<month>.txt`).
5. Department Management: add, update, try deleting a department with
   employees (blocked), delete your unused department.
6. Logout and log in as the employee (`e<id>` / `emp123`): check profile,
   attendance summary/percentage and payroll pages show only own data.
7. Close the application, reopen with `run.bat`: verify employees,
   attendance, payroll, departments and both logins persisted.
8. Resize the dashboard window: sidebar, cards and tables keep their layout.

## 4. Known limitations and unresolved issues

- **Not automated**: the interactive GUI clicks above (this development
  environment cannot render Swing windows). Every underlying service path is
  covered by automated cases.
- **Accepted compiler notes**: nine Swing-constructor `this-escape` lint
  warnings from standard `setLayout`/`setDefaultCloseOperation` calls; no
  overridden methods are involved.
- **Credentials**: stored as plain strings inside the serialized data files
  (masked in the UI, never logged); hashing is a future enhancement.
- **Storage model**: each mutation atomically rewrites its whole data file -
  safe at this scale, not a database engine.
- **Deletion semantics**: deleting an employee also deletes that employee's
  attendance and payroll records to keep stores consistent; exported slip
  files remain as archives.
- **Unresolved bugs**: none known at delivery time; all executed suites pass.

## 5. Screenshots

Actual application screenshots are collected under `screenshots/` using the
checklist in `screenshots/README.md`. No placeholder or generated images are
supplied as screenshots.
