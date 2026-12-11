package ems.model;

import ems.util.EMSException;
import ems.util.ValidationUtil;

import java.io.Serializable;

/**
 * Abstract base class for every person in the system (abstraction).
 *
 * Admin and Employee share real things: a name, an e-mail and a phone number,
 * plus the same validation rules for them. Putting those fields here removes
 * duplication (inheritance used only where it is meaningful, not for show).
 *
 * The class is abstract: "Person" alone is never instantiated, only Admin and
 * Employee objects exist. getRole() has no implementation here, so every child
 * MUST state what it is; println of a Person subclass also shows the role
 * through the overridden toString() (method overriding).
 */
public abstract class Person implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String email;
    private String phone;

    protected Person(String name, String email, String phone) throws EMSException {
        setName(name);
        setEmail(email);
        setPhone(phone);
    }

    /** Each subclass reports its own role, e.g. "ADMIN" or "EMPLOYEE". */
    public abstract String getRole();

    public String getName() {
        return name;
    }

    public final void setName(String name) throws EMSException {
        this.name = ValidationUtil.requireText(name, "Employee/Admin name");
    }

    public String getEmail() {
        return email;
    }

    public final void setEmail(String email) throws EMSException {
        this.email = ValidationUtil.requireEmail(email);
    }

    public String getPhone() {
        return phone;
    }

    public final void setPhone(String phone) throws EMSException {
        this.phone = ValidationUtil.requirePhone(phone);
    }

    @Override
    public String toString() {
        return getRole() + " | " + name + " | " + email + " | " + phone;
    }
}
