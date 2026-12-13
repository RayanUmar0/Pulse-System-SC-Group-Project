package pulse.mujeeb.controller;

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
import pulse.mujeeb.model.LabTest;
import pulse.mujeeb.model.Laboratory;

/**
 * Mujeeb - supporting admin screens for Search for Lab Test: Laboratories and Lab Test Catalogue (Administrator).
 * Call path: LabCataloguePanel / LaboratoriesPanel -> LabCatalogueController -> LabTest / Laboratory
 * A typed new test category is saved with LookupItem.findOrCreate and then appears in the patient's filter.
 */
public class LabCatalogueController {

    // ---------- lab tests ----------
    public Result<List<LabTest>> loadTests() {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        try { return Result.ok(LabTest.findAll(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    public Result<List<LookupItem>> loadCategories() {
        try { return Result.ok(LookupItem.findActive(LookupList.TEST_CATEGORY), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    public Result<List<LookupItem>> loadActiveLaboratories() {
        try { return Result.ok(LookupItem.findActiveLaboratories(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** Adds (testId = 0) or updates a lab test after validating every field. */
    public Result<Void> saveTest(long testId, long labId, String nameText, String categoryText, String priceText,
                                 String preparationText, boolean available) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        Validator.requireChoice(labId, "lab", "a laboratory", errors);
        String name = Validator.requireText(nameText, "name", "Test name", 2, 80, errors);
        String category = Validator.requireLookupName(categoryText, "category", "Category", errors);
        BigDecimal price = Validator.requireMoney(priceText, "price", "Price", errors);
        String preparation = Validator.optionalText(preparationText, "preparation", "Preparation", 500, errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            LabTest test = new LabTest(testId, name);
            test.setLabId(labId);
            test.setCategoryId(LookupItem.findOrCreate(LookupList.TEST_CATEGORY, category));
            test.setPrice(price);
            test.setPreparation(preparation.isEmpty() ? "No special preparation." : preparation);
            test.setAvailable(available);
            if (testId == 0) LabTest.insert(test); else LabTest.update(test);
            return Result.ok(null, testId == 0 ? "Lab test added." : "Lab test updated.");
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) return Result.fail("This laboratory already offers a test with this name.");
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    // ---------- laboratories ----------
    public Result<List<Laboratory>> loadLaboratories() {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        try { return Result.ok(Laboratory.findAll(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    public Result<List<LookupItem>> loadCities() {
        try { return Result.ok(LookupItem.findCities(), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** Adds (labId = 0) or updates a laboratory; the name must be unique inside its city. */
    public Result<Void> saveLaboratory(long labId, String nameText, String addressText, String cityText, String contactText) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validator.requireText(nameText, "name", "Laboratory name", 2, 80, errors);
        String address = Validator.requireText(addressText, "address", "Address", 3, 120, errors);
        String city = Validator.requireLookupName(cityText, "city", "City", errors);
        String contact = Validator.requirePhone(contactText, "contact", errors);
        try {
            if (name != null && city != null && Laboratory.existsByNameInCity(name, city, labId)) {
                errors.put("name", "A laboratory with this name already exists in " + city + ".");
            }
            if (!errors.isEmpty()) return Result.invalid(errors);
            long locationId = Location.findOrCreate(address, city);
            if (labId == 0) Laboratory.insert(name, locationId, contact); else Laboratory.update(labId, name, locationId, contact);
            return Result.ok(null, labId == 0 ? "Laboratory added." : "Laboratory updated.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }

    public Result<Void> setLaboratoryActive(long labId, boolean active) {
        if (!SessionContext.hasRole(Role.ADMIN)) return Result.fail(SessionContext.NOT_ALLOWED);
        if (labId <= 0) return Result.fail("Select a laboratory in the list first.");
        try {
            Laboratory.setActive(labId, active);
            return Result.ok(null, active ? "Laboratory reactivated." : "Laboratory deactivated. Its tests are hidden from patients.");
        } catch (SQLException exception) {
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
