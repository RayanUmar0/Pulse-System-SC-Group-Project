package pulse.controller;

import pulse.model.entity.Domain.LabTestEntry;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.LabCatalogueRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Checks administrator access and catalogue inputs before lab-test SQL is called. */
public final class LabCatalogueController {
    private final LabCatalogueRepository catalogue;

    public LabCatalogueController() { this(new LabCatalogueRepository()); }
    public LabCatalogueController(LabCatalogueRepository catalogue) { this.catalogue = catalogue; }

    public List<LabTestEntry> search(UserAccount admin, String query) throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        return catalogue.search(InputValidation.searchText(query, "search", 80));
    }

    public List<String[]> laboratories(UserAccount admin) throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        return catalogue.laboratories();
    }

    public long save(UserAccount admin, String idInput, String nameInput, String categoryInput,
                     String labIdInput, String priceInput, String preparationInput, String availabilityInput)
            throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        Long id = idInput == null || idInput.isBlank() ? null : InputValidation.id(idInput, "testId");
        String name = InputValidation.requiredText(nameInput, "testName", 2, 80);
        String category = InputValidation.requiredText(categoryInput, "category", 2, 40);
        long labId = InputValidation.id(labIdInput, "laboratory");
        BigDecimal price = InputValidation.money(priceInput, "price", true);
        String preparation = InputValidation.optionalText(preparationInput, "preparation", 500);
        String availability = InputValidation.choice(availabilityInput, "availability", "AVAILABLE", "UNAVAILABLE");
        try {
            return catalogue.save(id, labId, name, category, price, preparation, "AVAILABLE".equals(availability));
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidationException("testName", "This laboratory already has a test with that name.");
            }
            throw exception;
        }
    }
}
