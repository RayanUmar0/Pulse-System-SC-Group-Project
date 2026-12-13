package pulse.controller;

import pulse.model.entity.Domain.Profile;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.ProfileRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

/** Validates and saves self-service doctor and patient profile details. */
public final class ProfileController {
    private final ProfileRepository profiles;
    public ProfileController() { this(new ProfileRepository()); }
    public ProfileController(ProfileRepository profiles) { this.profiles = profiles; }

    public Profile load(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT, Role.DOCTOR);
        return profiles.load(user.id(), user.role());
    }

    public void savePatient(UserAccount user, String name, String phone, String dob,
                            String address, String city, String region) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        String validName = InputValidation.name(name, "name");
        String validPhone = InputValidation.phone(phone, "contact");
        LocalDate birthDate = InputValidation.pastOrTodayDate(dob, "dateOfBirth");
        if (birthDate.isBefore(LocalDate.now().minusYears(120))) throw new ValidationException("dateOfBirth", "Enter a realistic date of birth within the last 120 years.");
        String validAddress = InputValidation.requiredText(address, "address", 3, 120);
        String validCity = InputValidation.requiredText(city, "city", 2, 50);
        String validRegion = InputValidation.optionalText(region, "region", 50);
        profiles.savePatient(user.id(), validName, validPhone, birthDate, validAddress, validCity, validRegion);
    }

    public void saveDoctor(UserAccount user, String name, String phone, String specialty,
                           String qualifications, String experience, String fee,
                           String address, String city, String region) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        String validName = InputValidation.name(name, "name");
        String validPhone = InputValidation.phone(phone, "contact");
        String validSpecialty = InputValidation.requiredText(specialty, "specialty", 2, 60);
        String validQualifications = InputValidation.requiredText(qualifications, "qualifications", 2, 200);
        int years = InputValidation.experience(experience);
        BigDecimal consultationFee = InputValidation.money(fee, "fee", true);
        String validAddress = InputValidation.requiredText(address, "address", 3, 120);
        String validCity = InputValidation.requiredText(city, "city", 2, 50);
        String validRegion = InputValidation.optionalText(region, "region", 50);
        profiles.saveDoctor(user.id(), validName, validPhone, validSpecialty, validQualifications,
                years, consultationFee, validAddress, validCity, validRegion);
    }
}
