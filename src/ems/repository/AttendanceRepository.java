package ems.repository;

import ems.model.Attendance;
import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Permanent storage for attendance records (repository layer, Phase 5).
 *
 * Records live in data/attendance.dat. In memory they are kept in a map whose
 * key is "employeeId|date", which gives three guarantees for free:
 *
 * - Marking the same employee and day twice can never create duplicates; the
 *   second mark CORRECTS the existing record (status replaced, id kept).
 * - Finding the record of one employee on one day is a single map lookup.
 * - Month views are simple filtered copies of the values.
 *
 * Every mutation is written to disk immediately through FileStorageUtil's
 * atomic saveList, exactly like the employee repository.
 */
public class AttendanceRepository {

    private final Path dataFile;
    private final Map<String, Attendance> records = new LinkedHashMap<>();

    /** Production constructor: permanent storage in data/attendance.dat. */
    public AttendanceRepository() throws EMSException {
        this(FileStorageUtil.dataFile(FileStorageUtil.ATTENDANCE_FILE));
    }

    /** Test constructor with its own data file. */
    public AttendanceRepository(Path dataFile) throws EMSException {
        this.dataFile = dataFile;
        loadFromDisk();
    }

    // ---------- persistence ----------

    private void loadFromDisk() {
        try {
            for (Attendance saved : FileStorageUtil.loadList(dataFile, Attendance.class)) {
                records.putIfAbsent(keyOf(saved.getEmployeeId(), saved.getDate()), saved);
            }
        } catch (EMSException e) {
            System.out.println("WARNING while loading attendance: " + e.getMessage());
        }
    }

    private void saveToDisk() throws EMSException {
        FileStorageUtil.saveList(dataFile, allSortedById());
    }

    // ---------- marking ----------

    /**
     * Marks one day for one employee. If the day was already marked, the stored
     * record is corrected (status replaced) instead of duplicated.
     */
    public Attendance mark(int employeeId, LocalDate date, Attendance.Status status) throws EMSException {
        if (date == null || status == null) {
            throw new EMSException("Attendance date and status must be selected before marking.");
        }
        String key = keyOf(employeeId, date);
        Attendance stored = records.get(key);
        if (stored == null) {
            stored = new Attendance(nextAttendanceId(), employeeId, date, status);
            records.put(key, stored);
        } else {
            stored.setStatus(status);
        }
        saveToDisk();
        return stored;
    }

    public boolean exists(int employeeId, LocalDate date) {
        return records.containsKey(keyOf(employeeId, date));
    }

    public Optional<Attendance> findByEmployeeAndDate(int employeeId, LocalDate date) {
        return Optional.ofNullable(records.get(keyOf(employeeId, date)));
    }

    // ---------- list and search operations ----------

    /** Every record, sorted by record id: fresh copy, callers cannot corrupt the store. */
    public List<Attendance> allSortedById() {
        return records.values().stream()
                .sorted(Comparator.comparingInt(Attendance::getAttendanceId))
                .collect(Collectors.toList());
    }

    /** All records of one employee, ordered by date. */
    public List<Attendance> findByEmployee(int employeeId) {
        return records.values().stream()
                .filter(a -> a.getEmployeeId() == employeeId)
                .sorted(Comparator.comparing(Attendance::getDate))
                .collect(Collectors.toList());
    }

    /** Every record of one month across all employees, ordered by employee then date. */
    public List<Attendance> findByMonth(YearMonth month) {
        return records.values().stream()
                .filter(a -> matchesMonth(a, month))
                .sorted(Comparator.comparingInt(Attendance::getEmployeeId)
                        .thenComparing(Attendance::getDate))
                .collect(Collectors.toList());
    }

    /** Month view for the attendance screen: one employee, one month, by date. */
    public List<Attendance> findByEmployeeAndMonth(int employeeId, YearMonth month) {
        return records.values().stream()
                .filter(a -> a.getEmployeeId() == employeeId && matchesMonth(a, month))
                .sorted(Comparator.comparing(Attendance::getDate))
                .collect(Collectors.toList());
    }

    /** Every record of one specific calendar day, across all employees. */
    public List<Attendance> findByDate(LocalDate date) {
        return records.values().stream()
                .filter(a -> date != null && a.getDate().equals(date))
                .sorted(Comparator.comparingInt(Attendance::getEmployeeId))
                .collect(Collectors.toList());
    }

    private static boolean matchesMonth(Attendance record, YearMonth month) {
        if (month == null) {
            return true;
        }
        LocalDate date = record.getDate();
        return date.getYear() == month.getYear() && date.getMonth() == month.getMonth();
    }

    /** Removes every record of one employee (used when the employee is deleted). */
    public int deleteByEmployee(int employeeId) throws EMSException {
        int before = records.size();
        records.keySet().removeIf(key -> key.startsWith(employeeId + "|"));
        int removed = before - records.size();
        if (removed > 0) {
            saveToDisk();
        }
        return removed;
    }

    public int count() {
        return records.size();
    }

    private int nextAttendanceId() {
        return records.values().stream()
                .mapToInt(Attendance::getAttendanceId)
                .max()
                .orElse(0) + 1;
    }

    private static String keyOf(int employeeId, LocalDate date) {
        return employeeId + "|" + date;
    }
}
