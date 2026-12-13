package pulse.common.account.view;

import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import pulse.common.account.controller.AccountController;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.FormGrid;
import pulse.common.view.UiTask;

/**
 * Common - My Account (every role): account details on the left, change password on the right.
 * Call path: Change password -> onChangeClicked() -> AccountController.changePassword(...) -> User.updatePasswordHash
 */
public class MyAccountPanel extends BasePanel {
    private final AccountController controller = new AccountController();
    private final JLabel name = UiFactory.label("-", Theme.FONT_BODY_BOLD, Theme.TEXT);
    private final JLabel email = UiFactory.label("-");
    private final JLabel role = UiFactory.label("-");
    private final JLabel status = UiFactory.label("-");
    private final FormGrid form = new FormGrid(1);
    private final JPasswordField current = UiFactory.passwordField();
    private final JPasswordField fresh = UiFactory.passwordField();
    private final JPasswordField confirm = UiFactory.passwordField();

    public MyAccountPanel() {
        super("My Account", "Your sign-in details. Keep your password private.");
        JPanel details = new JPanel(new GridLayout(0, 2, Theme.SPACE_M, Theme.SPACE_M));
        details.add(UiFactory.hint("Full name"));
        details.add(name);
        details.add(UiFactory.hint("Email (sign-in)"));
        details.add(email);
        details.add(UiFactory.hint("Role"));
        details.add(role);
        details.add(UiFactory.hint("Account status"));
        details.add(status);

        form.addField("current", "Current password", true, current, "The password you signed in with");
        form.addField("password", "New password", true, fresh, "8 to 64 characters, a letter and a number");
        form.addField("confirm", "Confirm new password", true, confirm, "Type the new password again");
        JButton change = UiFactory.primaryButton("Change password");
        change.addActionListener(event -> onChangeClicked());
        form.addFull(UiFactory.buttonRow(change));

        addSideBySide(new JComponent[] {
                UiFactory.card("Account details", "Only an administrator can change your email or role.", details),
                UiFactory.card("Change password", null, form) }, 1, 1);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadMe, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            name.setText(result.getData().getFullName());
            email.setText(result.getData().getEmail());
            role.setText(result.getData().getRole().label());
            status.setText(result.getData().isActive() ? "Active" : "Inactive");
        });
    }

    private void onChangeClicked() {
        char[] oldPassword = current.getPassword();
        char[] newPassword = fresh.getPassword();
        char[] again = confirm.getPassword();
        UiTask.run(this, () -> controller.changePassword(oldPassword, newPassword, again), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Password changed");
            if (result.isSuccess()) { current.setText(""); fresh.setText(""); confirm.setText(""); }
        });
    }
}
