package pulse.huzaifa.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.model.Location;
import pulse.common.model.LookupList;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.huzaifa.model.DoctorProfile;

/**
 * Huzaifa - Use case: Manage Doctor Profile (actor: Doctor).
 * Call path: DoctorProfilePanel.onSaveClicked() -> saveProfile(...) -> Validator -> LookupItem.findOrCreate
 *            (new specialty) -> Location.findOrCreate -> DoctorProfile.update -> doctor_profile
 */
public class DoctorProfileController {

    /** Step 2 of the use case: show the doctor's current profile (empty form when nothing saved yet). */
    public Result<DoctorProfile> loadMyProfile() {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        try {
            DoctorProfile profile = DoctorProfile.findByUserId(SessionContext.userId());
            if (profile == null) {
                profile = new DoctorProfile(SessionContext.userId(), SessionContext.currentUser().getFullName(),
                        SessionContext.currentUser().getEmail());
            }
            String message = profile.isComplete() ? "Your saved profile is shown."
                    : "Your profile is not complete yet. Fill the form so patients can find you.";
            return Result.ok(profile, message);
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** Specialty dropdown (active rows of table specialty). */
    public Result<List<LookupItem>> loadSpecialties() {
        try {
            return Result.ok(LookupItem.findActive(LookupList.SPECIALTY), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /** City dropdown (every city saved in table location). */
    public Result<List<LookupItem>> loadCities() {
        try {
            return Result.ok(LookupItem.findCities(), "");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    /**
     * Steps 5-7: validate every field, save a NEW specialty / city if the doctor typed one,
     * then UPDATE doctor_profile. The new specialty immediately appears in Search Doctor.
     */
    public Result<DoctorProfile> saveProfile(String specialtyText, String qualificationsText, String experienceText,
                                             String addressText, String cityText, String contactText, String feeText) {
        if (!SessionContext.hasRole(Role.DOCTOR)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String specialty = Validator.requireLookupName(specialtyText, "specialty", "Specialty", errors);
        String qualifications = Validator.requireText(qualificationsText, "qualifications", "Qualifications", 2, 200, errors);
        Integer experience = Validator.requireWholeNumber(experienceText, "experience", "Experience", 0, 60, errors);
        String address = Validator.requireText(addressText, "address", "Clinic address", 3, 120, errors);
        String city = Validator.requireLookupName(cityText, "city", "City", errors);
        String contact = Validator.requirePhone(contactText, "contact", errors);
        BigDecimal fee = Validator.requireMoney(feeText, "fee", "Consultation fee", errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            DoctorProfile profile = new DoctorProfile(SessionContext.userId(), SessionContext.currentUser().getFullName(),
                    SessionContext.currentUser().getEmail());
            profile.setSpecialtyId(LookupItem.findOrCreate(LookupList.SPECIALTY, specialty));
            profile.setSpecialtyName(specialty);
            profile.setQualifications(qualifications);
            profile.setExperienceYears(experience);
            profile.setAddressLine(address);
            profile.setCity(city);
            profile.setContactNumber(contact);
            profile.setConsultationFee(fee);
            long locationId = Location.findOrCreate(address, city);
            DoctorProfile.update(profile, locationId);
            return Result.ok(profile, "Doctor profile updated successfully.");
        } catch (SQLException exception) {
            DbErrors.log(exception);
            return Result.fail("Unable to save the profile. Please try again.");
        }
    }
}
