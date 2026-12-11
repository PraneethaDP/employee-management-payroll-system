package ems.util;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable file storage for the whole application (utility layer).
 *
 * Every repository saves and loads through this class only. Rules applied here:
 *
 * - Saving is ATOMIC: data is first written completely into a ".tmp" file and
 *   only then moved over the real file. If the disk or power fails halfway,
 *   the previous good file is never left half-written.
 * - Missing files are normal (first start): loading returns an empty list.
 * - Broken/corrupted files are NEVER deleted: the unreadable file is renamed
 *   to "name.dat.yyyymmdd-hhmmss.corrupt" so the user's data survives, and a
 *   clear message explains what happened.
 * - Saved data is type-checked on load, so a file that contains something
 *   unexpected (for example payroll objects inside employees.dat) is treated
 *   as corrupt rather than crashing the application with ClassCastException.
 */
public final class FileStorageUtil {

    public static final String DATA_DIR = "data";

    public static final String EMPLOYEES_FILE = "employees.dat";
    public static final String ATTENDANCE_FILE = "attendance.dat";
    public static final String PAYROLL_FILE = "payroll.dat";
    public static final String ADMIN_FILE = "admin.dat";
    public static final String DEPARTMENTS_FILE = "departments.dat";

    private static final DateTimeFormatter BACKUP_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private FileStorageUtil() {
        // Utility class: static methods only.
    }

    // ---------- paths and directories ----------

    /** Creates the data folder when missing and returns the path of a data file. */
    public static Path dataFile(String fileName) throws EMSException {
        ensureDataDirectory();
        return Paths.get(DATA_DIR, fileName);
    }

    public static void ensureDataDirectory() throws EMSException {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
        } catch (IOException e) {
            throw new EMSException("Could not create the data folder '" + DATA_DIR + "': "
                    + e.getMessage(), e);
        }
    }

    public static boolean exists(Path file) {
        return file != null && Files.exists(file);
    }

    /** Makes sure all five application data files exist (empty ones are created). */
    public static void ensureAppDataFiles() throws EMSException {
        ensureDataDirectory();
        ensureEmptyListFile(EMPLOYEES_FILE);
        ensureEmptyListFile(ATTENDANCE_FILE);
        ensureEmptyListFile(PAYROLL_FILE);
        ensureEmptyListFile(ADMIN_FILE);
        ensureEmptyListFile(DEPARTMENTS_FILE);
    }

    private static void ensureEmptyListFile(String fileName) throws EMSException {
        Path file = Paths.get(DATA_DIR, fileName);
        if (!Files.exists(file)) {
            saveList(file, new ArrayList<Serializable>());
        }
    }

    // ---------- saving ----------

    /**
     * Writes the whole list of records to the file in one atomic step.
     * Repositories call this after every add/update/delete, so memory and
     * file never drift apart.
     */
    public static <T extends Serializable> void saveList(Path file, List<T> items) throws EMSException {
        if (file == null) {
            throw new EMSException("Internal error: no data file path was provided.");
        }
        List<T> data = items == null ? new ArrayList<>() : new ArrayList<>(items);
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(
                    Files.newOutputStream(temp, StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE))) {
                out.writeObject(data);
                out.flush();
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new EMSException("Could not save data to '" + file + "': " + e.getMessage(), e);
        }
    }

    // ---------- loading ----------

    /**
     * Reads a list of records. Missing file -> empty list. Corrupted or wrong
     * content -> the file is preserved under a ".corrupt" backup name and an
     * EMSException with a beginner-friendly explanation is thrown.
     */
    public static <T> List<T> loadList(Path file, Class<T> expectedType) throws EMSException {
        if (file == null) {
            throw new EMSException("Internal error: no data file path was provided.");
        }
        if (!Files.exists(file)) {
            return new ArrayList<>(); // first start: nothing saved yet
        }
        Object raw;
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            raw = in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw corruptFile(file, "it could not be read (" + e.getClass().getSimpleName() + ")");
        }
        if (!(raw instanceof List)) {
            throw corruptFile(file, "it does not contain a saved list of records");
        }
        List<?> content = (List<?>) raw;
        List<T> result = new ArrayList<>(content.size());
        for (Object element : content) {
            if (element == null || !expectedType.isInstance(element)) {
                throw corruptFile(file, "it contains unexpected data");
            }
            result.add(expectedType.cast(element));
        }
        return result;
    }

    // ---------- corruption handling ----------

    /**
     * Renames the unreadable file to "<name>.<timestamp>.corrupt" (keeping the
     * user's data) and returns the explanation to show. When even renaming
     * fails, the file is left completely untouched.
     */
    private static EMSException corruptFile(Path file, String reason) {
        String backupName = file.getFileName() + "." + LocalDateTime.now().format(BACKUP_STAMP) + ".corrupt";
        Path backup = file.resolveSibling(backupName);
        String outcome;
        try {
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            outcome = "A copy of your old file was kept as '" + backup + "'. "
                    + "Please check the data folder before re-entering records.";
        } catch (IOException e) {
            outcome = "The file '" + file + "' could not be moved, so it was left exactly as it is. "
                    + "No data was deleted.";
        }
        return new EMSException("The data file '" + file + "' seems damaged: " + reason + ". "
                + "The application will continue with an empty list for this data type. " + outcome);
    }
}
