package ems.repository;

import ems.model.Admin;
import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Permanent storage for admin accounts (repository layer, Phase 4).
 *
 * data/admin.dat holds the admins. When the file is missing or empty (first
 * start), the default administrator "admin / admin123" is created ONCE and
 * saved; it is never forced back over existing data. The login service of the
 * GUI phase asks this repository to authenticate an admin.
 */
public final class AdminRepository {

    private final Path dataFile;
    private final Map<Integer, Admin> admins = new LinkedHashMap<>();

    public AdminRepository() throws EMSException {
        this(FileStorageUtil.dataFile(FileStorageUtil.ADMIN_FILE));
    }

    /** Test constructor with its own data file. */
    public AdminRepository(Path dataFile) throws EMSException {
        this.dataFile = dataFile;
        loadFromDisk();
        if (admins.isEmpty()) {
            seedDefaultAdmin();
        }
    }

    private void loadFromDisk() {
        try {
            for (Admin saved : FileStorageUtil.loadList(dataFile, Admin.class)) {
                admins.putIfAbsent(saved.getAdminId(), saved);
            }
        } catch (EMSException e) {
            System.out.println("WARNING while loading admins: " + e.getMessage());
        }
    }

    private void seedDefaultAdmin() throws EMSException {
        Admin first = new Admin(1, "System Administrator",
                "admin@company.com", "+911234567890", "admin", "admin123");
        admins.put(first.getAdminId(), first);
        saveToDisk();
    }

    private void saveToDisk() throws EMSException {
        FileStorageUtil.saveList(dataFile, all());
    }

    // ---------- operations ----------

    public List<Admin> all() {
        return admins.values().stream()
                .sorted((a, b) -> Integer.compare(a.getAdminId(), b.getAdminId()))
                .collect(Collectors.toList());
    }

    public Optional<Admin> findById(int adminId) {
        return Optional.ofNullable(admins.get(adminId));
    }

    public boolean usernameExists(String username) {
        return admins.values().stream().anyMatch(a -> a.getUsername().equals(username));
    }

    /** Adds a new admin; admin ids and usernames must both be unique. */
    public Admin save(Admin admin) throws EMSException {
        if (admin == null) {
            throw new EMSException("Admin record must not be empty.");
        }
        if (findById(admin.getAdminId()).isPresent()) {
            throw new EMSException("Admin ID " + admin.getAdminId() + " already exists.");
        }
        if (usernameExists(admin.getUsername())) {
            throw new EMSException("Admin username '" + admin.getUsername() + "' is already taken.");
        }
        admins.put(admin.getAdminId(), admin);
        saveToDisk();
        return admin;
    }

    /** Applies changes of an existing admin (e.g. new password) and saves. */
    public void update(Admin admin) throws EMSException {
        if (admin == null || !admins.containsKey(admin.getAdminId())) {
            throw new EMSException("Cannot update: admin ID "
                    + (admin == null ? "?" : admin.getAdminId()) + " does not exist.");
        }
        admins.put(admin.getAdminId(), admin);
        saveToDisk();
    }

    /** Admin account count, used by the startup summary of Main. */
    public int count() {
        return admins.size();
    }

    /**
     * Finds the admin whose credentials match exactly, otherwise null.
     * The login service of Phase 7 calls exactly this method.
     */
    public Admin authenticate(String username, String password) {
        for (Admin admin : admins.values()) {
            if (admin.authenticate(username, password)) {
                return admin;
            }
        }
        return null;
    }
}
