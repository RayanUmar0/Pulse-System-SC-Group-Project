package pulse.controller;

import pulse.model.entity.Domain.Disease;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.DiseaseRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.sql.SQLException;
import java.util.List;

/** Reads disease information for signed-in users and lets administrators create/update it. */
public final class DiseaseController {
    private final DiseaseRepository diseases;
    public DiseaseController() { this(new DiseaseRepository()); }
    public DiseaseController(DiseaseRepository diseases) { this.diseases=diseases; }

    public List<Disease> search(UserAccount user, String query) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT, Role.DOCTOR, Role.ADMIN);
        return diseases.search(InputValidation.searchText(query,"search",80));
    }

    public List<Disease> allForDiagnosis(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.DOCTOR);
        return diseases.all();
    }

    public long save(UserAccount user, String diseaseIdInput, String name, String symptoms,
                     String causes, String description, String treatment, String specialty)
            throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.ADMIN);
        Long diseaseId = diseaseIdInput == null || diseaseIdInput.isBlank()
                ? null : InputValidation.id(diseaseIdInput,"diseaseId");
        String validName = InputValidation.requiredText(name,"diseaseName",2,80);
        String validSymptoms = InputValidation.requiredText(symptoms,"symptoms",2,500);
        String validCauses = InputValidation.optionalText(causes,"causes",500);
        String validDescription = InputValidation.requiredText(description,"description",5,1000);
        String validTreatment = InputValidation.optionalText(treatment,"treatment",1000);
        String validSpecialty = InputValidation.optionalText(specialty,"specialty",60);
        try {
            return diseases.save(user.id(),diseaseId,validName,validSymptoms,validCauses,validDescription,validTreatment,validSpecialty);
        } catch (SQLException exception) {
            if (exception.getErrorCode()==1062) throw new ValidationException("diseaseName","A disease with this name already exists.");
            throw exception;
        }
    }
}
