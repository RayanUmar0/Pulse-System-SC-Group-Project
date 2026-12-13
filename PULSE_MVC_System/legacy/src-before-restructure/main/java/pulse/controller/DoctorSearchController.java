package pulse.controller;

import pulse.model.entity.Domain.Doctor;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.DoctorRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Validates patient search filters and returns matching active doctor profiles. */
public final class DoctorSearchController {
    private final DoctorRepository doctors;
    public DoctorSearchController() { this(new DoctorRepository()); }
    public DoctorSearchController(DoctorRepository doctors) { this.doctors = doctors; }

    public List<Doctor> search(UserAccount user, String name, String specialty, String city,
                               String symptoms, String minFee, String maxFee,
                               boolean availableOnly) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT, Role.ADMIN);
        String n = InputValidation.searchText(name, "name", 50);
        String s = InputValidation.searchText(specialty, "specialty", 60);
        String c = InputValidation.searchText(city, "city", 50);
        String sy = InputValidation.searchText(symptoms, "symptoms", 100);
        BigDecimal min = minFee == null || minFee.isBlank() ? null : InputValidation.money(minFee, "minFee", true);
        BigDecimal max = maxFee == null || maxFee.isBlank() ? null : InputValidation.money(maxFee, "maxFee", true);
        if (min != null && max != null && min.compareTo(max) > 0) throw new ValidationException("maxFee", "Maximum fee must be greater than or equal to minimum fee.");
        return doctors.search(n, s, c, sy, min, max, availableOnly);
    }

    public List<String> specialties() throws SQLException { return doctors.specialties(); }
    public List<String> cities() throws SQLException { return doctors.cities(); }
}
