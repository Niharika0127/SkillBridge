package com.skillswap.service;

import com.skillswap.dao.UserDAO;
import com.skillswap.exception.BusinessRuleException;
import com.skillswap.exception.DuplicateRecordException;
import com.skillswap.exception.InvalidUserException;
import com.skillswap.model.Admin;
import com.skillswap.model.Student;
import com.skillswap.model.User;
import com.skillswap.util.InputValidator;
import com.skillswap.util.PasswordUtil;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * User business logic + in-memory collections (Milestone 2) backed by MySQL (Milestone 5).
 *
 *  ArrayList<User>        -> ordered list of all users (display / filter / traverse)
 *  HashMap<Integer,User>  -> O(1) lookup by user ID
 *  HashSet<String>        -> O(1) "is this email taken?" check (a Set cannot hold duplicates)
 *
 * MySQL is the permanent store; the collections are a cache loaded at start-up and updated on every change.
 */
public class UserService {
    private final UserDAO userDAO;
    private final List<User> users = new ArrayList<>();
    private final Map<Integer, User> usersById = new HashMap<>();
    private final Set<String> emails = new HashSet<>();

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public void loadFromDatabase() throws SQLException {
        users.clear();
        usersById.clear();
        emails.clear();
        for (User u : userDAO.findAll()) {
            cache(u);
        }
    }

    private void cache(User u) {
        users.add(u);
        usersById.put(Integer.valueOf(u.getId()), u);      // int -> Integer (boxing)
        emails.add(u.getEmail().toLowerCase());
    }

    // ---------- registration ----------

    public Student registerStudent(String name, String email, String password, String department, String bio)
            throws InvalidUserException, DuplicateRecordException, SQLException {
        String n = InputValidator.normalizeName(name);
        String e = InputValidator.normalizeEmail(email);
        InputValidator.validatePassword(password);
        String d = InputValidator.normalizeDepartment(department);
        String b = InputValidator.normalizeBio(bio);
        if (emails.contains(e)) {
            throw new DuplicateRecordException("Email already registered: " + e);
        }
        Student student = new Student(0, n, e, PasswordUtil.hash(password), d, b);
        insertAndCache(student);
        return student;
    }

    public Admin registerAdmin(String name, String email, String password) throws InvalidUserException, DuplicateRecordException, SQLException {
        String n = InputValidator.normalizeName(name);
        String e = InputValidator.normalizeEmail(email);
        InputValidator.validatePassword(password);
        if (emails.contains(e)) {
            throw new DuplicateRecordException("Email already registered: " + e);
        }
        Admin admin = new Admin(0, n, e, PasswordUtil.hash(password), "ADMIN", "Platform administrator");
        insertAndCache(admin);
        return admin;
    }

    private void insertAndCache(User user) throws DuplicateRecordException, SQLException {
        try {
            user.setId(userDAO.insert(user));
        } catch (SQLIntegrityConstraintViolationException ex) {
            // The UNIQUE constraint in MySQL is the last line of defence against duplicates.
            throw new DuplicateRecordException("Email already registered (rejected by database).");
        }
        cache(user);
    }

    /** Creates a default admin account if the database has none yet. */
    public void ensureAdmin() throws InvalidUserException, DuplicateRecordException, SQLException {
        for (User u : users) {
            if (u instanceof Admin) {
                return;
            }
        }
        registerAdmin("System Admin", "admin@skillswap.edu", "admin123");
    }

    public User authenticate(String email, String password) throws InvalidUserException {
        String e = email == null ? "" : email.trim().toLowerCase();
        String hash = PasswordUtil.hash(password == null ? "" : password);
        for (User u : users) {
            if (u.getEmail().equals(e) && u.getPasswordHash().equals(hash)) {
                return u;
            }
        }
        throw new InvalidUserException("Invalid email or password.");
    }

    // ---------- searching ----------

    /** @return the user or null if not found. */
    public User findById(int id) {
        return usersById.get(Integer.valueOf(id));
    }

    public User getById(int id) throws InvalidUserException {
        User u = findById(id);
        if (u == null) {
            throw new InvalidUserException("No user found with ID " + id + ".");
        }
        return u;
    }

    public User findByEmail(String email) {
        String e = email == null ? "" : email.trim().toLowerCase();
        for (User u : users) {                              // enhanced for-loop traversal
            if (u.getEmail().equals(e)) {
                return u;
            }
        }
        return null;
    }

    /** Goes to MySQL (not the cache) - used to demonstrate that PreparedStatement treats input as data. */
    public User findByEmailInDatabase(String email) throws SQLException {
        return userDAO.findByEmail(email);
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(users);                      // defensive copy
    }

    public List<Student> getStudents() {
        List<Student> students = new ArrayList<>();
        for (User u : users) {
            if (u instanceof Student) {
                students.add((Student) u);
            }
        }
        return students;
    }

    public List<Student> filterStudentsByDepartment(String department) {
        List<Student> result = new ArrayList<>();
        String wanted = department == null ? "" : department.trim();
        for (Student s : getStudents()) {
            if (s.getDepartment() != null && s.getDepartment().equalsIgnoreCase(wanted)) {
                result.add(s);
            }
        }
        return result;
    }

    // ---------- update / delete ----------

    public void updateProfile(int id, String name, String department, String bio)
            throws InvalidUserException, SQLException {
        User user = getById(id);
        String n = InputValidator.normalizeName(name);
        String d = InputValidator.normalizeDepartment(department);
        String b = InputValidator.normalizeBio(bio);
        userDAO.update(id, n, d, b);                        // database first; if it fails nothing changes in memory
        user.setName(n);
        user.setDepartment(d);
        user.setBio(b);
    }

    public void updateEmail(int id, String newEmail)
            throws InvalidUserException, DuplicateRecordException, SQLException {
        User user = getById(id);
        String e = InputValidator.normalizeEmail(newEmail);
        if (!e.equals(user.getEmail()) && emails.contains(e)) {
            throw new DuplicateRecordException("Email already registered: " + e);
        }
        try {
            userDAO.updateEmail(id, e);
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new DuplicateRecordException("Email already registered (rejected by database).");
        }
        emails.remove(user.getEmail());
        emails.add(e);
        user.setEmail(e);
    }

    /** Deletes a user only if they have no bookings, reviews or messages (foreign keys protect history). */
    public void deleteUser(int id) throws InvalidUserException, BusinessRuleException, SQLException {
        User user = getById(id);
        try {
            userDAO.delete(id);
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new BusinessRuleException("Cannot delete " + user.getName()
                    + ": the user has bookings, reviews or messages that must be kept.");
        }
        Iterator<User> it = users.iterator();               // Iterator allows safe removal while traversing
        while (it.hasNext()) {
            if (it.next().getId() == id) {
                it.remove();
            }
        }
        usersById.remove(Integer.valueOf(id));
        emails.remove(user.getEmail());
    }

    /** Re-reads one user's rating from MySQL after a new review. */
    public void refreshRating(int userId) throws SQLException {
        User fresh = userDAO.findById(userId);
        User cached = findById(userId);
        if (fresh instanceof Student && cached instanceof Student) {
            ((Student) cached).setAverageRating(((Student) fresh).getAverageRating());
            ((Student) cached).setReviewCount(((Student) fresh).getReviewCount());
        }
    }
}
