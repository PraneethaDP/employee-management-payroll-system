package ems.repository;

import ems.model.Payroll;
import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Permanent storage for payroll records (repository layer, Phase 6).
 *
 * Records live in data/payroll.dat. In memory they are kept in a map keyed by
 * "employeeId|yyyy-MM", which makes two required guarantees structural:
 *
 * - Duplicate monthly payroll is impossible: save() rejects a second record
 *   for the same employee and month, so generation must go through
 *   update() when an authorized correction is needed.
 * - Finding "the payroll of employee X for month Y" is one map lookup.
 *
 * As with every repository, the constructor loads the file (missing file means
 * first start) and each mutation saves immediately and atomically.
 */
public class PayrollRepository {

    private final Path dataFile;
    private final Map<String, Payroll> records = new LinkedHashMap<>();

    /** Production constructor: permanent storage in data/payroll.dat. */
    public PayrollRepository() throws EMSException {
        this(FileStorageUtil.dataFile(FileStorageUtil.PAYROLL_FILE));
    }

    /** Test constructor with its own data file. */
    public PayrollRepository(Path dataFile) throws EMSException {
        this.dataFile = dataFile;
        loadFromDisk();
    }

    // ---------- persistence ----------

    private void loadFromDisk() {
        try {
            for (Payroll saved : FileStorageUtil.loadList(dataFile, Payroll.class)) {
                records.putIfAbsent(keyOf(saved.getEmployeeId(), saved.getPayrollMonth()), saved);
            }
        } catch (EMSException e) {
            System.out.println("WARNING while loading payroll: " + e.getMessage());
        }
    }

    private void saveToDisk() throws EMSException {
        FileStorageUtil.saveList(dataFile, allSortedForHistory());
    }

    // ---------- saving / updating ----------

    /** Inserts a NEW monthly payroll; a duplicate employee+month is rejected. */
    public void save(Payroll payroll) throws EMSException {
        if (payroll == null) {
            throw new EMSException("Payroll record must not be empty.");
        }
        String key = keyOf(payroll.getEmployeeId(), payroll.getPayrollMonth());
        if (records.containsKey(key)) {
            throw new EMSException("A payroll for employee " + payroll.getEmployeeId()
                    + " already exists for " + payroll.getPayrollMonth()
                    + ". Use a payroll correction instead of generating it twice.");
        }
        records.put(key, payroll);
        saveToDisk();
    }

    /** Replaces the record of an EXISTING employee+month (authorized correction). */
    public void update(Payroll payroll) throws EMSException {
        if (payroll == null) {
            throw new EMSException("Payroll record must not be empty.");
        }
        String key = keyOf(payroll.getEmployeeId(), payroll.getPayrollMonth());
        Payroll existing = records.get(key);
        if (existing == null) {
            throw new EMSException("Cannot correct payroll: no record exists for employee "
                    + payroll.getEmployeeId() + " and month " + payroll.getPayrollMonth() + ".");
        }
        if (existing.getPayrollId() != payroll.getPayrollId()) {
            throw new EMSException("Payroll corrections must keep the original payroll ID ("
                    + existing.getPayrollId() + ").");
        }
        records.put(key, payroll);
        saveToDisk();
    }

    public boolean existsForMonth(int employeeId, YearMonth month) {
        return records.containsKey(keyOf(employeeId, month));
    }

    // ---------- finding ----------

    public Optional<Payroll> findByPayrollId(int payrollId) {
        return records.values().stream()
                .filter(p -> p.getPayrollId() == payrollId)
                .findFirst();
    }

    /** The exact record of one employee for one month, if it was generated. */
    public Optional<Payroll> findByEmployeeAndMonth(int employeeId, YearMonth month) {
        return Optional.ofNullable(records.get(keyOf(employeeId, month)));
    }

    /** Salary history of one employee, oldest month first. */
    public List<Payroll> findByEmployee(int employeeId) {
        return records.values().stream()
                .filter(p -> p.getEmployeeId() == employeeId)
                .sorted(Comparator.comparing(Payroll::getPayrollMonth))
                .collect(Collectors.toList());
    }

    /** Every payroll record of one month across all employees, by employee id. */
    public List<Payroll> findByMonth(YearMonth month) {
        return records.values().stream()
                .filter(p -> p.getPayrollMonth().equals(month))
                .sorted(Comparator.comparingInt(Payroll::getEmployeeId))
                .collect(Collectors.toList());
    }

    /** All records, sorted by employee id and then month: fresh copy every time. */
    public List<Payroll> allSortedForHistory() {
        return records.values().stream()
                .sorted(Comparator.comparingInt(Payroll::getEmployeeId)
                        .thenComparing(Payroll::getPayrollMonth))
                .collect(Collectors.toList());
    }

    public int count() {
        return records.size();
    }

    /** Next free payroll id (1 above the current maximum). */
    public int nextPayrollId() {
        return records.values().stream()
                .mapToInt(Payroll::getPayrollId)
                .max()
                .orElse(0) + 1;
    }

    /** Removes every payroll record of one employee (employee deletion cleanup). */
    public int deleteByEmployee(int employeeId) throws EMSException {
        List<String> doomed = new ArrayList<>();
        for (Payroll p : records.values()) {
            if (p.getEmployeeId() == employeeId) {
                doomed.add(keyOf(p.getEmployeeId(), p.getPayrollMonth()));
            }
        }
        for (String key : doomed) {
            records.remove(key);
        }
        if (!doomed.isEmpty()) {
            saveToDisk();
        }
        return doomed.size();
    }

    private static String keyOf(int employeeId, YearMonth month) {
        return employeeId + "|" + month;
    }
}
