package pulse.controller;

import java.sql.SQLException;
import java.util.List;
import pulse.model.PasswordHasher;
import pulse.model.entity.Domain.AccountChange;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.AccountRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

/** Administrator-only account search, creation, editing and status changes. */
public final class AccountAdminController {
    private final AccountRepository accounts;
    public AccountAdminController() { this(new AccountRepository()); }
    public AccountAdminController(AccountRepository accounts) { this.accounts=accounts; }

    public List<UserAccount> search(UserAccount admin, String query) throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        return accounts.searchAccounts(InputValidation.searchText(query,"search",100));
    }

    public long create(UserAccount admin, String nameInput, String emailInput,
                       String password, String confirmation, String roleInput, String labIdInput)
            throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        String name = InputValidation.name(nameInput,"name");
        String email = InputValidation.email(emailInput);
        char[] pass = password == null ? new char[0] : password.toCharArray();
        char[] confirm = confirmation == null ? new char[0] : confirmation.toCharArray();
        String validPassword = InputValidation.password(pass,"password");
        InputValidation.password(confirm,"confirmPassword");
        if (!java.util.Arrays.equals(pass,confirm)) throw new ValidationException("confirmPassword","Passwords do not match.");
        Role role = parseRole(roleInput);
        Long labId = role == Role.LAB_TECHNICIAN ? InputValidation.id(labIdInput,"laboratory") : null;
        try {
            return accounts.createAccountByAdmin(admin.id(),name,email,PasswordHasher.hash(validPassword.toCharArray()),role,labId);
        } catch (SQLException exception) {
            if (exception.getErrorCode()==1062) throw new ValidationException("email","That email is already registered.");
            throw exception;
        }
    }

    public void update(UserAccount admin, String targetIdInput, String nameInput, String emailInput,
                       String roleInput, String statusInput, String labIdInput)
            throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        long targetId = InputValidation.id(targetIdInput,"user");
        String name = InputValidation.name(nameInput,"name");
        String email = InputValidation.email(emailInput);
        Role role = parseRole(roleInput);
        boolean active = "ACTIVE".equals(InputValidation.choice(statusInput,"status","ACTIVE","INACTIVE"));
        Long labId = role == Role.LAB_TECHNICIAN ? InputValidation.id(labIdInput,"laboratory") : null;
        try {
            accounts.updateAccount(admin.id(),targetId,name,email,role,active,labId);
        } catch (SQLException exception) {
            if (exception.getErrorCode()==1062) throw new ValidationException("email","That email is already used by another account.");
            throw exception;
        }
    }

    public List<AccountChange> history(UserAccount admin, String targetIdInput) throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        return accounts.changeHistory(InputValidation.id(targetIdInput,"user"));
    }

    public List<String[]> laboratories(UserAccount admin) throws SQLException, ValidationException {
        ControllerAccess.require(admin, Role.ADMIN);
        return accounts.laboratories();
    }

    private Role parseRole(String value) throws ValidationException {
        String role = InputValidation.choice(value,"role","PATIENT","DOCTOR","LAB_TECHNICIAN","ADMIN");
        return Role.valueOf(role);
    }
}
