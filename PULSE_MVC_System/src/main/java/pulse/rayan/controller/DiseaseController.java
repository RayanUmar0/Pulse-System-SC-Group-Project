package pulse.rayan.controller;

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
import pulse.rayan.model.Disease;

/**
 * Rayan - Use case: Manage Disease Information (Administrator) + read-only Disease Information (Patient, Doctor).
 * Call path: ManageDiseasePanel.onSaveClicked() -> saveDisease(...) -> Validator + duplicate check
 *            -> LookupItem.findOrCreate (specialty) -> Disease.insert / update
 */
public class DiseaseController {

    /** Search by name or symptom. Any signed-in role may read disease information. */
    public Result<List<Disease>> searchDiseases(String text) {
        if (SessionContext.currentUser() == null) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String clean = Validator.optionalSearch(text, "search", "Search", 80, errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            List<Disease> found = Disease.search(clean);
            return Result.ok(found, found.size() + " disease(s).");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    public Result<List<LookupItem>> loadSpecialties() {
        try { return Result.ok(LookupItem.findActive(LookupList.SPECIALTY), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /**
     * Add (diseaseId = 0) or update. Alternate 1: when the name already exists, the admin is told so and asked
     * to update that record instead. Alternate 2: invalid fields are shown under each field.
     */
    public Result<Void> saveDisease(long diseaseId, String nameText, String symptomsText, String causesText,
                                    String descriptionText, String treatmentText, String specialtyText) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireText(nameText, "name", "Disease name", 2, 80, errors);
        if (name != null && !name.matches("[\\p{L}][\\p{L}\\p{N} ()'/-]*")) {
            errors.put("name", "Disease name can contain letters, numbers, spaces, brackets and hyphens.");
        }
        String symptoms = Validator.requireText(symptomsText, "symptoms", "Symptoms", 3, 500, errors);
        String causes = Validator.optionalText(causesText, "causes", "Causes", 500, errors);
        String description = Validator.requireText(descriptionText, "description", "Description", 3, 1000, errors);
        String treatment = Validator.optionalText(treatmentText, "treatment", "Treatment information", 1000, errors);
        String specialty = Validator.clean(specialtyText).isEmpty() ? ""
                : Validator.requireLookupName(specialtyText, "specialty", "Related specialty", errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            long existing = Disease.findIdByName(name);
            if (existing > 0 && existing != diseaseId) {
                errors.put("name", "Record already exists. Select \"" + name + "\" in the list to update it.");
                return Result.invalid(errors);
            }
            Disease disease = new Disease(diseaseId, name);
            disease.setSymptoms(symptoms);
            disease.setCauses(causes);
            disease.setDescription(description);
            disease.setTreatment(treatment);
            disease.setSpecialtyId(specialty.isEmpty() ? 0 : LookupItem.findOrCreate(LookupList.SPECIALTY, specialty));
            if (diseaseId == 0) Disease.insert(disease, SessionContext.userId());
            else Disease.update(disease, SessionContext.userId());
            return Result.ok(null, diseaseId == 0 ? "Disease information saved successfully." : "Record is updated now.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
