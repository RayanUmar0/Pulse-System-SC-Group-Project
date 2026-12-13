package pulse.huzaifa.controller;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.model.Location;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.huzaifa.model.PatientProfile;

/**
 * Huzaifa - Use case: Manage Patient Profile (actor: Patient).
 * Call path: PatientProfilePanel.onSaveClicked() -> saveProfile(...) -> Validator
 *            -> Location.findOrCreate -> PatientProfile.update -> user_account + patient_profile
 */
public class PatientProfileController {

    /** Shows the current profile; empty fields are shown when details were not added yet (alternate 1). */
    public Result<PatientProfile> loadMyProfile() {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            PatientProfile profile = PatientProfile.findByUserId(SessionContext.userId());
            if (profile == null) return Result.fail("Your account was not found.");
            String message = profile.getDateOfBirth() == null ? "Some details are missing. Please complete your profile."
                    : "Your saved profile is shown.";
            return Result.ok(profile, message);
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    public Result<List<LookupItem>> loadCities() {
        try {
            return Result.ok(LookupItem.findCities(), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Validates name, contact, date of birth (past, age <= 120), address and city, then saves. */
    public Result<PatientProfile> saveProfile(String nameText, String contactText, LocalDate dateOfBirth,
                                              String addressText, String cityText) {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireName(nameText, "name", "Full name", errors);
        String contact = Validator.requirePhone(contactText, "contact", errors);
        LocalDate dob = Validator.requireDateOfBirth(dateOfBirth, "dob", errors);
        String address = Validator.requireText(addressText, "address", "Address", 3, 120, errors);
        String city = Validator.requireLookupName(cityText, "city", "City", errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            PatientProfile profile = new PatientProfile(SessionContext.userId(), name, SessionContext.currentUser().getEmail());
            profile.setContactNumber(contact);
            profile.setDateOfBirth(dob);
            profile.setAddressLine(address);
            profile.setCity(city);
            PatientProfile.update(profile, Location.findOrCreate(address, city));
            SessionContext.currentUser().setFullName(name);
            return Result.ok(profile, "Patient profile updated successfully.");
        } catch (SQLException exception) {
            DbErrors.log(exception);
            return Result.fail("Unable to save the profile. Please try again.");
        }
    }
}
