package pulse.mujeeb.controller;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.model.User;
import pulse.common.result.Result;
import pulse.common.session.PasswordHasher;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.mujeeb.model.UserAccount;

/**
 * Mujeeb - Use case: Manage User Accounts (Administrator): search, create, update, deactivate / reactivate.
 * Call path: ManageAccountsPanel.onSaveClicked() -> updateAccount(...) -> Validator + rules -> UserAccount.update
 * Rules: a Lab Technician must have a laboratory; the last active administrator cannot deactivate or demote themself.
 */
public class ManageAccountsController {

    public Result<List<UserAccount>> search(String text, Role role) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        String clean = Validator.clean(text);
        if (clean.length() > 100) {
            Map<String, String> errors = new LinkedHashMap<>();
            errors.put("search", "Search text must be at most 100 characters.");
            return Result.invalid(errors);
        }
        try {
            List<UserAccount> found = UserAccount.search(clean, role);
            return Result.ok(found, found.size() + " account(s).");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    public Result<List<LookupItem>> loadLaboratories() {
        try { return Result.ok(LookupItem.findActiveLaboratories(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    public Result<List<Object[]>> loadRecentChanges() {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        try { return Result.ok(UserAccount.findRecentChanges(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** Alternate scenario "Create New Account": name, email, initial password and role (+ lab for technicians). */
    public Result<Long> createAccount(String nameText, String emailText, char[] password, char[] confirm, Role role, long labId) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireName(nameText, "name", "Full name", errors);
        String email = Validator.requireEmail(emailText, "email", errors);
        Validator.requirePassword(password, confirm, "password", "confirm", errors);
        if (role == null) errors.put("role", "Please select a role.");
        if (role == Role.LAB_TECHNICIAN) Validator.requireChoice(labId, "lab", "a laboratory for the lab technician", errors);
        try {
            if (email != null && User.existsByEmail(email, 0)) errors.put("email", "This email is already registered.");
            if (!errors.isEmpty()) return Result.invalid(errors);
            long id = UserAccount.create(name, email, PasswordHasher.hash(password), role, role == Role.LAB_TECHNICIAN ? labId : 0,
                    SessionContext.userId());
            return Result.ok(id, "User account created successfully.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Main scenario: update name, email, role (and lab). */
    public Result<Void> updateAccount(long userId, String nameText, String emailText, Role role, long labId) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (userId <= 0) return Result.fail("Select an account in the list first.");
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireName(nameText, "name", "Full name", errors);
        String email = Validator.requireEmail(emailText, "email", errors);
        if (role == null) errors.put("role", "Please select a role.");
        if (role == Role.LAB_TECHNICIAN) Validator.requireChoice(labId, "lab", "a laboratory for the lab technician", errors);
        try {
            UserAccount current = UserAccount.findById(userId);
            if (current == null) return Result.fail("This account no longer exists.");
            if (email != null && User.existsByEmail(email, userId)) errors.put("email", "This email is already registered.");
            if (!errors.isEmpty()) return Result.invalid(errors);
            if (current.getRole() == Role.ADMIN && role != Role.ADMIN && current.isActive() && User.countActiveAdmins() <= 1) {
                return Result.fail("This is the last active administrator, so the role cannot be changed.");
            }
            UserAccount.update(userId, name, email, role, role == Role.LAB_TECHNICIAN ? labId : 0, SessionContext.userId());
            return Result.ok(null, "User account updated successfully.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Alternate scenario "Deactivate or Reactivate" (the View asks for confirmation first). */
    public Result<Void> setActive(long userId, boolean active) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (userId <= 0) return Result.fail("Select an account in the list first.");
        try {
            UserAccount current = UserAccount.findById(userId);
            if (current == null) return Result.fail("This account no longer exists.");
            if (current.isActive() == active) return Result.fail("The account is already " + (active ? "active." : "inactive."));
            if (!active && current.getRole() == Role.ADMIN && User.countActiveAdmins() <= 1) {
                return Result.fail("The last active administrator cannot be deactivated.");
            }
            UserAccount.setStatus(userId, active, SessionContext.userId());
            return Result.ok(null, active ? "Account reactivated." : "Account deactivated. It can no longer sign in.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
