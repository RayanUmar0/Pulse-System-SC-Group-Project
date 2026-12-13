package pulse.mujeeb.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import pulse.common.session.Role;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.mujeeb.controller.ManageAccountsController;
import pulse.mujeeb.model.UserAccount;

/**
 * Mujeeb - Use case: Manage User Accounts (Administrator).
 * Call path: Save changes -> onSaveClicked() -> ManageAccountsController.updateAccount(...) -> UserAccount.update
 *            Create       -> onSaveClicked() (new account) -> createAccount(...) -> UserAccount.create -> User.insertAccount
 */
public class ManageAccountsPanel extends BasePanel {
    private final ManageAccountsController controller = new ManageAccountsController();
    private final FormGrid searchForm = new FormGrid(3, 300);
    private final JTextField searchText = UiFactory.textField(100);
    private final JComboBox<Object> roleFilter = new JComboBox<>(new Object[] { "All roles", Role.PATIENT, Role.DOCTOR, Role.LAB_TECHNICIAN, Role.ADMIN });
    private final DataTable table = new DataTable("ID", "Name", "Email", "Role", "Status", "Laboratory");

    private final FormGrid form = new FormGrid(1);
    private final UiFactory.Pill mode = new UiFactory.Pill("New account", Theme.PRIMARY_TINT, Theme.NAVY);
    private final JTextField name = UiFactory.textField(100);
    private final JTextField email = UiFactory.textField(150);
    private final JComboBox<Role> role = new JComboBox<>(Role.values());
    private final LookupComboBox lab = new LookupComboBox("Select a laboratory", false);
    private final JPasswordField password = UiFactory.passwordField();
    private final JPasswordField confirm = UiFactory.passwordField();
    private final JLabel statusValue = UiFactory.label("-");
    private final JButton save = UiFactory.primaryButton("Create account");
    private final JButton deactivate = UiFactory.dangerButton("Deactivate");
    private final JButton reactivate = UiFactory.secondaryButton("Reactivate");
    private final DataTable changes = new DataTable("Log ID", "When", "Administrator", "Account", "Action");
    private final Map<Long, UserAccount> shown = new HashMap<>();
    private long editingId = 0;

    public ManageAccountsPanel() {
        super("Manage User Accounts", "Create accounts (lab technicians too), change details and roles, deactivate or reactivate.");
        UiFactory.styleInput(roleFilter);
        UiFactory.styleInput(role);
        role.setSelectedItem(Role.PATIENT);
        JButton search = UiFactory.primaryButton("Search");
        search.addActionListener(event -> onSearchClicked());
        searchText.addActionListener(event -> onSearchClicked());
        roleFilter.addActionListener(event -> onSearchClicked());
        searchForm.addField("search", "Name or email", false, searchText, "Leave blank to list everyone");
        searchForm.addField("roleFilter", "Role", false, roleFilter, "Filter by role");
        searchForm.addField("go", " ", false, UiFactory.buttonRow(search), " ");
        addCard("Find accounts", searchForm);
        table.onSelect(this::onAccountSelected);

        role.addActionListener(event -> lab.setEnabled(role.getSelectedItem() == Role.LAB_TECHNICIAN));
        lab.setEnabled(false);
        form.addFull(mode);
        form.addField("name", "Full name", true, name, "Letters only");
        form.addField("email", "Email", true, email, "Must not belong to another account");
        form.addField("role", "Role", true, role, "Decides which menu the user sees after sign in");
        form.addField("lab", "Laboratory", false, lab, "Required only for a Lab Technician");
        form.addField("password", "Initial password", true, password, "New accounts only: 8+ characters, a letter and a number");
        form.addField("confirm", "Confirm password", true, confirm, "Type the same password again");
        form.addField("status", "Account status", false, statusValue, "Use Deactivate / Reactivate to change it");
        save.addActionListener(event -> onSaveClicked());
        JButton newAccount = UiFactory.secondaryButton("New account");
        newAccount.addActionListener(event -> startNewAccount());
        deactivate.addActionListener(event -> onStatusClicked(false));
        reactivate.addActionListener(event -> onStatusClicked(true));
        form.addFull(UiFactory.buttonRow(save, newAccount));
        form.addFull(UiFactory.buttonRow(reactivate, deactivate));
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Accounts", "Select an account to edit it", table),
                UiFactory.card("Account details", null, form) }, 3, 2);
        addCard("Change history", "Who changed which account, and when", changes);
        startNewAccount();
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadLaboratories, labs -> {
            if (labs.isSuccess()) lab.setItems(labs.getData());
            onSearchClicked();
        });
    }

    private void onSearchClicked() {
        String text = searchText.getText();
        Role filter = roleFilter.getSelectedItem() instanceof Role r ? r : null;
        UiTask.run(this, () -> controller.search(text, filter), result -> {
            searchForm.showErrors(result.getFieldErrors());
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (UserAccount a : result.getData()) {
                shown.put(a.getId(), a);
                rows.add(new Object[] { a.getId(), a.getFullName(), a.getEmail(), a.getRole().label(),
                        a.isActive() ? "Active" : "Inactive", a.getLabName().isEmpty() ? "-" : a.getLabName() });
            }
            table.setRows(rows, "No account matches this search. Clear the text or choose All roles.");
            loadChanges();
        });
    }

    private void loadChanges() {
        UiTask.run(this, controller::loadRecentChanges, result -> {
            if (result.isSuccess()) changes.setRows(result.getData(), "No account changes recorded yet.");
        });
    }

    /** Step 4: show the selected user's name, email, role and status. */
    private void onAccountSelected() {
        UserAccount a = shown.get(table.selectedId());
        if (a == null) return;
        editingId = a.getId();
        mode.setText("Editing account " + a.getId());
        name.setText(a.getFullName());
        email.setText(a.getEmail());
        role.setSelectedItem(a.getRole());
        lab.selectById(a.getLabId());
        statusValue.setText(a.isActive() ? "Active" : "Inactive");
        password.setText("");
        confirm.setText("");
        password.setEnabled(false);
        confirm.setEnabled(false);
        save.setText("Save changes");
        deactivate.setEnabled(a.isActive());
        reactivate.setEnabled(!a.isActive());
        form.clearErrors();
    }

    private void startNewAccount() {
        editingId = 0;
        mode.setText("New account");
        name.setText(""); email.setText(""); password.setText(""); confirm.setText("");
        role.setSelectedItem(Role.PATIENT);
        lab.setSelectedIndex(0);
        statusValue.setText("New accounts start Active");
        password.setEnabled(true);
        confirm.setEnabled(true);
        save.setText("Create account");
        deactivate.setEnabled(false);
        reactivate.setEnabled(false);
        form.clearErrors();
    }

    private void onSaveClicked() {
        long id = editingId;
        String nameText = name.getText();
        String emailText = email.getText();
        Role chosenRole = (Role) role.getSelectedItem();
        long labId = lab.selectedId();
        if (id == 0) {
            char[] pass = password.getPassword();
            char[] again = confirm.getPassword();
            UiTask.run(this, () -> controller.createAccount(nameText, emailText, pass, again, chosenRole, labId), result -> {
                form.showErrors(result.getFieldErrors());
                showOutcome(result, "Account created");
                if (result.isSuccess()) { startNewAccount(); onSearchClicked(); }
            });
        } else {
            UiTask.run(this, () -> controller.updateAccount(id, nameText, emailText, chosenRole, labId), result -> {
                form.showErrors(result.getFieldErrors());
                showOutcome(result, "Account updated");
                if (result.isSuccess()) onSearchClicked();
            });
        }
    }

    /** Asks for confirmation, then deactivates / reactivates the selected account. */
    private void onStatusClicked(boolean active) {
        long id = editingId;
        String message = active ? name.getText() + " will be able to sign in again."
                : name.getText() + " will not be able to sign in until an administrator reactivates the account.";
        if (id > 0 && !Popup.confirm(this, active ? "Reactivate this account?" : "Deactivate this account?", message,
                active ? "Yes, reactivate" : "Yes, deactivate", !active)) return;
        UiTask.run(this, () -> controller.setActive(id, active), result -> {
            showOutcome(result, active ? "Account reactivated" : "Account deactivated");
            if (result.isSuccess()) { startNewAccount(); onSearchClicked(); }
        });
    }
}
