package pulse.common.auth.controller;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.User;
import pulse.common.result.Result;
import pulse.common.session.PasswordHasher;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;

/**
 * Use case: Sign in / Register / First administrator setup (shared by all roles, folder common/auth).
 * Call path: LoginPanel / RegisterPanel / FirstAdminPanel -> AuthController -> User -> user_account.
 * The role always comes from the database row, never from the sign-in form.
 */
public class AuthController {

    /**
     * Sign in. Validates email + password, reads the account, checks the hash and the ACTIVE status,
     * then stores the user in SessionContext. Same screen for Patient, Doctor, Lab Technician and Admin.
     */
    public Result<User> signIn(String emailInput, char[] password) {
        Map<String, String> errors = new LinkedHashMap<>();
        String email = Validator.requireEmail(emailInput, "email", errors);
        if (password == null || password.length == 0) errors.put("password", "Password is required.");
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            User user = User.findByEmail(email);
            String hash = user == null ? null : User.findPasswordHash(email);
            if (user == null || !PasswordHasher.verify(password, hash)) {
                return Result.fail("Email or password is incorrect.");
            }
            if (!user.isActive()) return Result.fail("This account is deactivated. Please contact the administrator.");
            SessionContext.signIn(user);
            return Result.ok(user, "Welcome, " + user.getFullName() + ".");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Self registration for Patient or Doctor only (Lab Technicians and Admins are created by an Admin).
     * Validates name, email (and that it is not registered yet), password + confirmation.
     */
    public Result<Long> register(String nameInput, String emailInput, char[] password, char[] confirm, Role role) {
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireName(nameInput, "name", "Full name", errors);
        String email = Validator.requireEmail(emailInput, "email", errors);
        Validator.requirePassword(password, confirm, "password", "confirm", errors);
        if (role != Role.PATIENT && role != Role.DOCTOR) errors.put("role", "Choose Patient or Doctor.");
        try {
            if (email != null && User.existsByEmail(email, 0)) errors.put("email", "This email is already registered.");
            if (!errors.isEmpty()) return Result.invalid(errors);
            long id = User.insertAccount(name, email, PasswordHasher.hash(password), role, 0);
            return Result.ok(id, "Account created. You can sign in now.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** True when no ACTIVE administrator exists, so the "First administrator" button must be shown. */
    public Result<Boolean> isFirstAdminNeeded() {
        try {
            return Result.ok(User.countActiveAdmins() == 0, "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Creates the first administrator; refused when an active admin already exists. */
    public Result<Long> createFirstAdmin(String nameInput, String emailInput, char[] password, char[] confirm) {
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireName(nameInput, "name", "Full name", errors);
        String email = Validator.requireEmail(emailInput, "email", errors);
        Validator.requirePassword(password, confirm, "password", "confirm", errors);
        try {
            if (User.countActiveAdmins() > 0) return Result.fail("An administrator already exists. Please sign in.");
            if (email != null && User.existsByEmail(email, 0)) errors.put("email", "This email is already registered.");
            if (!errors.isEmpty()) return Result.invalid(errors);
            long id = User.insertAccount(name, email, PasswordHasher.hash(password), Role.ADMIN, 0);
            return Result.ok(id, "Administrator created. Please sign in.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Re-reads the logged-in account each time a screen opens. If an admin deactivated it meanwhile,
     * the session ends ("a deactivated account cannot continue an existing session").
     */
    public Result<User> refreshSession() {
        User current = SessionContext.currentUser();
        if (current == null) return Result.fail("Please sign in.");
        try {
            User fresh = User.findById(current.getId());
            if (fresh == null || !fresh.isActive()) {
                SessionContext.signOut();
                return Result.fail("Your account was deactivated. Please contact the administrator.");
            }
            SessionContext.signIn(fresh);
            return Result.ok(fresh, "");
        } catch (SQLException exception) {
            return Result.ok(current, ""); // keep working offline; each save shows its own DB error
        }
    }

    /** Sign out: forget the logged-in user. */
    public void signOut() {
        SessionContext.signOut();
    }
}
