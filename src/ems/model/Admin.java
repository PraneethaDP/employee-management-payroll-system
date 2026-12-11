package ems.model;

import java.io.Serializable;
import ems.util.EMSException;
import ems.util.ValidationUtil;

/**
 * An administrator account (model class).
 *
 * Inheritance: Admin IS-A Person, so name/e-mail/phone validation is inherited.
 * Interface: Admin is Authenticatable because admins log in too; the same
 * login service can therefore validate admins and employees through one
 * interface call (polymorphism).
 *
 * The password is intentionally never printed by toString(): a model class must
 * not leak secrets into logs or tables.
 */
public final class Admin extends Person implements Authenticatable, Serializable {

    private static final long serialVersionUID = 1L;

    private final int adminId;
    private String username;
    private String password;

    public Admin(int adminId, String name, String email, String phone,
                 String username, String password) throws EMSException {
        super(name, email, phone);
        this.adminId = ValidationUtil.requireRange(adminId, 1, 999999, "Admin ID");
        setUsername(username);
        setPassword(password);
    }

    public int getAdminId() {
        return adminId;
    }

    @Override
    public String getUsername() {
        return username;
    }

    public final void setUsername(String username) throws EMSException {
        this.username = ValidationUtil.requireText(username, "Admin username");
    }

    public final void setPassword(String password) throws EMSException {
        this.password = ValidationUtil.requireText(password, "Admin password");
    }

    @Override
    public boolean authenticate(String username, String password) {
        return this.username.equals(username) && this.password.equals(password);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public String toString() {
        return "ADMIN #" + adminId + " | " + getUsername()
                + " | " + getName() + " | " + getEmail() + " | " + getPhone();
    }
}
