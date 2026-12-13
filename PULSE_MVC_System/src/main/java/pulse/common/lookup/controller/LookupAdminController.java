package pulse.common.lookup.controller;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupList;
import pulse.common.model.LookupItem;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;

/**
 * Admin screen "Lookup Lists" (common): add, rename, deactivate/reactivate specialties and test categories.
 * Call path: LookupAdminPanel -> LookupAdminController -> LookupItem -> specialty / test_category
 */
public class LookupAdminController {

    /** Rows {id, name, status, used by} of one list. Admin only. */
    public Result<List<String[]>> loadList(LookupList list) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            return Result.ok(LookupItem.findAllForAdmin(list), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Adds a value (Title Case); when it exists already the existing row is kept. */
    public Result<Long> addValue(LookupList list, String nameInput) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireLookupName(nameInput, "name", list.label(), list.maxLength(), errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            if (LookupItem.findIdByName(list, name) > 0) return Result.fail("\"" + name + "\" is already in the list.");
            return Result.ok(LookupItem.findOrCreate(list, name), "\"" + name + "\" added. It now appears in every " + list.label().toLowerCase() + " dropdown.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Renames the selected value. Old records show the new name automatically (they store the id). */
    public Result<Void> rename(LookupList list, long id, String nameInput) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        if (id <= 0) return Result.fail("Select a row in the table first.");
        String name = Validator.requireLookupName(nameInput, "name", list.label(), list.maxLength(), errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            long existing = LookupItem.findIdByName(list, name);
            if (existing > 0 && existing != id) return Result.fail("\"" + name + "\" already exists.");
            LookupItem.rename(list, id, name);
            return Result.ok(null, "Renamed to \"" + name + "\".");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Deactivated values disappear from new choices but stay on old records. */
    public Result<Void> setActive(LookupList list, long id, boolean active) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (id <= 0) return Result.fail("Select a row in the table first.");
        try {
            LookupItem.setActive(list, id, active);
            return Result.ok(null, active ? "Value reactivated." : "Value deactivated. Old records keep it.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
