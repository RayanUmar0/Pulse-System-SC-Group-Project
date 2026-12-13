package pulse.huzaifa.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.model.LookupList;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.huzaifa.model.DoctorProfile;

/**
 * Huzaifa - Use case: Search for Doctor (actor: Patient).
 * Call path: SearchDoctorPanel.onSearchClicked() -> searchDoctors(...) -> Validator -> DoctorProfile.search(...)
 */
public class SearchDoctorController {

    /** Specialty filter options. */
    public Result<List<LookupItem>> loadSpecialties() {
        try {
            return Result.ok(LookupItem.findActive(LookupList.SPECIALTY), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** City filter options. */
    public Result<List<LookupItem>> loadCities() {
        try {
            return Result.ok(LookupItem.findCities(), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Validates the filters (name text, fee number) and searches. All filters blank = all doctors (alternate 1).
     * No result = friendly "no doctor found" message (alternate 2).
     */
    public Result<List<DoctorProfile>> searchDoctors(long specialtyId, String city, String nameText, String maxFeeText,
                                                     boolean onlyAvailable) {
        if (!SessionContext.hasRole(Role.PATIENT, Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.optionalSearch(nameText, "name", "Doctor name", 60, errors);
        if (name != null && !name.isEmpty() && !name.matches(Validator.NAME_PATTERN)) {
            errors.put("name", "Doctor name can contain letters and spaces only.");
        }
        BigDecimal maxFee = null;
        if (!Validator.clean(maxFeeText).isEmpty()) maxFee = Validator.requireMoney(maxFeeText, "fee", "Maximum fee", errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            List<DoctorProfile> found = DoctorProfile.search(specialtyId, Validator.clean(city), name, maxFee, onlyAvailable);
            boolean anyFilter = specialtyId > 0 || !Validator.clean(city).isEmpty() || !name.isEmpty() || maxFee != null || onlyAvailable;
            String where = Validator.clean(city).isEmpty() ? "" : " in " + Validator.clean(city);
            String message = found.isEmpty() ? "No doctor matches these filters."
                    : anyFilter ? found.size() + " doctor(s) found" + where + "."
                    : "Showing all " + found.size() + " doctor(s). Choose any one filter to narrow the list.";
            return Result.ok(found, message);
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
