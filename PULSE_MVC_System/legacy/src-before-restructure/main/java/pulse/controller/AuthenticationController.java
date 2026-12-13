package pulse.controller;

import java.sql.SQLException;
import pulse.model.PasswordHasher;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.AccountRepository;
import pulse.model.repository.CatalogRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

/** Coordinates account input checks, password hashing and account persistence. */
public final class AuthenticationController {
    private final AccountRepository accounts;

    public AuthenticationController() { this(new AccountRepository()); }
    public AuthenticationController(AccountRepository accounts) { this.accounts = accounts; }

    public UserAccount login(String emailInput, char[] password) throws SQLException, ValidationException {
        String email = InputValidation.email(emailInput);
        if (password == null || password.length == 0) throw new ValidationException("password", "Enter your password.");
        AccountRepository.Credentials credentials = accounts.findCredentials(email);
        if (credentials == null || !PasswordHasher.verify(password, credentials.passwordHash())) {
            throw new ValidationException("password", "Email or password is incorrect.");
        }
        if (!credentials.account().active()) throw new ValidationException("email", "This account is inactive. Contact an administrator.");
        return credentials.account();
    }

    public long register(String nameInput, String emailInput, char[] password,
                         char[] confirmation, Role role) throws SQLException, ValidationException {
        String name = InputValidation.name(nameInput, "name");
        String email = InputValidation.email(emailInput);
        if (role != Role.PATIENT && role != Role.DOCTOR) throw new ValidationException("role", "Choose Patient or Doctor for self-registration.");
        String passwordText = InputValidation.password(password, "password");
        InputValidation.password(confirmation, "confirmPassword");
        if (!java.util.Arrays.equals(password, confirmation)) throw new ValidationException("confirmPassword", "Passwords do not match.");
        try {
            return accounts.createPublicAccount(name, email, PasswordHasher.hash(passwordText.toCharArray()), role);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) throw new ValidationException("email", "That email is already registered.");
            throw exception;
        }
    }

    public boolean firstAdminNeeded() throws SQLException { return accounts.firstAdminNeeded(); }

    /** Runs one-time sample catalogue preparation and returns whether first-admin setup is needed. */
    public boolean prepareApplication() throws SQLException {
        new CatalogRepository().seedCatalogIfEmpty();
        return accounts.firstAdminNeeded();
    }

    public long createFirstAdmin(String nameInput, String emailInput, char[] password,
                                 char[] confirmation) throws SQLException, ValidationException {
        if (!accounts.firstAdminNeeded()) throw new ValidationException("role", "An administrator account already exists.");
        String name = InputValidation.name(nameInput, "name");
        String email = InputValidation.email(emailInput);
        String passwordText = InputValidation.password(password, "password");
        InputValidation.password(confirmation, "confirmPassword");
        if (!java.util.Arrays.equals(password, confirmation)) throw new ValidationException("confirmPassword", "Passwords do not match.");
        try {
            return accounts.createFirstAdmin(name, email, PasswordHasher.hash(passwordText.toCharArray()));
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) throw new ValidationException("email", "That email is already registered.");
            throw exception;
        }
    }
}
