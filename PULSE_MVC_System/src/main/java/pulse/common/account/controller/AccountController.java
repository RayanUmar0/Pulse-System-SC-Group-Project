package pulse.common.account.controller;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.User;
import pulse.common.result.Result;
import pulse.common.session.PasswordHasher;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;

/**
 * Common - My Account (every role): see your account details and change your password.
 * Call path: MyAccountPanel.onChangeClicked() -> changePassword(...) -> Validator + PasswordHasher
 *            -> User.findPasswordHash / User.updatePasswordHash (SQL)
 */
public class AccountController {

    /** The signed-in user, read fresh from the database. */
    public Result<User> loadMe() {
        if (SessionContext.currentUser() == null) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            return Result.ok(User.findById(SessionContext.userId()), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Rules: current password required and correct; new password 8-64 characters with a letter and a number,
     * no spaces; confirmation must match; the new password must be different from the current one.
     */
    public Result<Void> changePassword(char[] current, char[] fresh, char[] confirm) {
        if (SessionContext.currentUser() == null) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        if (current == null || current.length == 0) errors.put("current", "Enter your current password.");
        Validator.requirePassword(fresh, confirm, "password", "confirm", errors);
        if (errors.isEmpty() && Arrays.equals(current, fresh)) errors.put("password", "The new password must be different from the current one.");
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            String stored = User.findPasswordHash(SessionContext.currentUser().getEmail());
            if (stored == null || !PasswordHasher.verify(current, stored)) {
                errors.put("current", "The current password is not correct.");
                return Result.invalid(errors);
            }
            User.updatePasswordHash(SessionContext.userId(), PasswordHasher.hash(fresh));
            return Result.ok(null, "Password changed. Use the new password next time you sign in.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
