package ems.model;

import java.util.List;
import java.util.Optional;

/**
 * Interface for CRUD management of any record type.
 *
 * The employee / attendance / payroll services of the later phases implement
 * this contract, so the whole application shares one vocabulary for "manage
 * records": add, update, delete, find by id, find by name and list all.
 *
 * Generic type <T> means the same interface works for Employee, Attendance and
 * Payroll without duplicating code. Optional is used for searches, because
 * "not found" is a normal outcome, not an error.
 */
public interface Manageable<T> {

    void add(T record) throws Exception;

    void update(T record) throws Exception;

    void delete(String id) throws Exception;

    Optional<T> findById(String id);

    List<T> findByName(String namePart);

    List<T> findAll();
}
