package ems.model;

/**
 * Interface for anyone who can log in.
 *
 * Admin (username/password chosen by the company) and Employee (credentials
 * linked to the employee record) both implement it. The login service of Phase
 * 7 can therefore validate any user through this single contract without
 * caring whether the person is an admin or an employee (polymorphism).
 */
public interface Authenticatable {

    /** Returns true only when both the username and the password match. */
    boolean authenticate(String username, String password);

    String getUsername();
}
