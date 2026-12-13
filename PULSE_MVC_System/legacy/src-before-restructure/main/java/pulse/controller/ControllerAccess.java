package pulse.controller;

import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.validation.ValidationException;

import java.sql.SQLException;

/** Shared checks that protect controller actions by the active account's role. */
final class ControllerAccess {
    private ControllerAccess() { }

    static void require(UserAccount user, Role... roles) throws SQLException, ValidationException {
        if (user == null || !user.active()) throw new ValidationException("session", "Sign in with an active account first.");
        for (Role role : roles) if (user.role() == role) return;
        throw new ValidationException("session", "Your account role does not have permission for this action.");
    }
}
