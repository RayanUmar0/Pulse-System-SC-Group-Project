package pulse.common.auth.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import pulse.common.auth.controller.AuthController;
import pulse.common.model.User;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.theme.PulseLogo;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.FormGrid;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;

/**
 * Common - Use cases: Sign in, Register (Patient / Doctor), First administrator setup.
 * Left: the PULSE brand panel. Right: one card that switches between the three forms.
 * There is NO role dropdown on Sign in: the role is read from the database after the password check.
 * Call path: onSignInClicked() -> AuthController.signIn(email, password) -> User.findByEmail(...)
 */

public class AuthScreen extends JPanel {
    private final AuthController controller = new AuthController();
    private final Consumer<User> onSignedIn;
    private final CardLayout forms = new CardLayout();
    private final JPanel formArea = new JPanel(forms);
    private final UiFactory.Pill status = new UiFactory.Pill(" ", Theme.BACKGROUND, Theme.TEXT_MUTED);

    // sign in
    private final FormGrid loginForm = new FormGrid(1);
    private final JTextField loginEmail = UiFactory.textField(150);
    private final JPasswordField loginPassword = UiFactory.passwordField();
    private final JButton firstAdminButton = UiFactory.linkButton("First administrator setup");

    // register
    private final FormGrid registerForm = new FormGrid(1);
    private final JTextField registerName = UiFactory.textField(100);
    private final JTextField registerEmail = UiFactory.textField(150);
    private final JPasswordField registerPassword = UiFactory.passwordField();
    private final JPasswordField registerConfirm = UiFactory.passwordField();
    private final JRadioButton patientRadio = UiFactory.radio("Patient");
    private final JRadioButton doctorRadio = UiFactory.radio("Doctor");

    // first admin
    private final FormGrid adminForm = new FormGrid(1);
    private final JTextField adminName = UiFactory.textField(100);
    private final JTextField adminEmail = UiFactory.textField(150);
    private final JPasswordField adminPassword = UiFactory.passwordField();
    private final JPasswordField adminConfirm = UiFactory.passwordField();

    public AuthScreen(Consumer<User> onSignedIn) {
        super(new BorderLayout());
        this.onSignedIn = onSignedIn;
        setBackground(Theme.BACKGROUND);
        add(new BrandPanel(), BorderLayout.WEST);

        formArea.setOpaque(false);
        formArea.add(buildSignIn(), "signin");
        formArea.add(buildRegister(), "register");
        formArea.add(buildFirstAdmin(), "admin");

        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        formArea.setAlignmentX(Component.CENTER_ALIGNMENT);
        column.add(formArea);
        column.add(Box.createVerticalStrut(Theme.SPACE_M));
        status.setAlignmentX(Component.CENTER_ALIGNMENT);
        status.setFont(Theme.FONT_BODY);
        column.add(status);
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(Theme.BACKGROUND);
        center.add(column);
        add(center, BorderLayout.CENTER);
    }

    /** Called when the screen is shown: clears the forms and checks if a first admin is needed. */
    public void reset(String message) {
        loginPassword.setText("");
        loginForm.clearErrors();
        forms.show(formArea, "signin");
        if (message == null || message.isBlank()) clearStatus(); else showInfo(message);
        firstAdminButton.setVisible(false);
        UiTask.run(null, controller::isFirstAdminNeeded, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            firstAdminButton.setVisible(Boolean.TRUE.equals(result.getData()));
        });
    }

    private JComponent buildSignIn() {
        loginForm.addField("email", "Email", true, loginEmail, "The email you registered with");
        loginForm.addField("password", "Password", true, loginPassword, "8 to 64 characters");
        JCheckBox show = UiFactory.checkBox("Show password", false);
        show.addActionListener(event -> loginPassword.setEchoChar(show.isSelected() ? (char) 0 : '•'));
        loginPassword.setEchoChar('•');
        loginForm.addFull(show);
        JButton signIn = UiFactory.primaryButton("Sign in");
        signIn.addActionListener(event -> onSignInClicked());
        loginPassword.addActionListener(event -> onSignInClicked());
        loginEmail.addActionListener(event -> loginPassword.requestFocusInWindow());
        loginForm.addFull(UiFactory.buttonRow(signIn));

        JButton register = UiFactory.linkButton("Create a patient or doctor account");
        register.addActionListener(event -> { clearStatus(); forms.show(formArea, "register"); });
        firstAdminButton.addActionListener(event -> { clearStatus(); forms.show(formArea, "admin"); });
        JPanel links = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        links.setOpaque(false);
        links.add(UiFactory.hint("New to PULSE?"));
        links.add(register);
        loginForm.addFull(links);
        loginForm.addFull(firstAdminButton);
        return formCard("Welcome back", "One sign in for every role.", loginForm);
    }

    private JComponent buildRegister() {
        ButtonGroup roles = new ButtonGroup();
        roles.add(patientRadio);
        roles.add(doctorRadio);
        patientRadio.setSelected(true);
        registerForm.addField("role", "I am a", true, UiFactory.optionRow(patientRadio, doctorRadio),
                "Lab technicians are created by the administrator");
        registerForm.addField("name", "Full name", true, registerName, "Letters only, e.g. Ali Raza");
        registerForm.addField("email", "Email", true, registerEmail, "e.g. ali@example.com");
        registerForm.addField("password", "Password", true, registerPassword, "8 to 64 characters, a letter and a number");
        registerForm.addField("confirm", "Confirm password", true, registerConfirm, "Type the same password again");
        JButton create = UiFactory.primaryButton("Create account");
        create.addActionListener(event -> onRegisterClicked());
        JButton back = UiFactory.secondaryButton("Back to sign in");
        back.addActionListener(event -> { clearStatus(); forms.show(formArea, "signin"); });
        registerForm.addFull(UiFactory.buttonRow(create, back));
        return formCard("Create an account", "It takes less than a minute.", registerForm);
    }

    private JComponent buildFirstAdmin() {
        adminForm.addField("name", "Full name", true, adminName, "Letters only");
        adminForm.addField("email", "Email", true, adminEmail, "e.g. admin@pulse.pk");
        adminForm.addField("password", "Password", true, adminPassword, "8 to 64 characters, a letter and a number");
        adminForm.addField("confirm", "Confirm password", true, adminConfirm, "Type the same password again");
        JButton create = UiFactory.primaryButton("Create administrator");
        create.addActionListener(event -> onCreateAdminClicked());
        JButton back = UiFactory.secondaryButton("Back to sign in");
        back.addActionListener(event -> { clearStatus(); forms.show(formArea, "signin"); });
        adminForm.addFull(UiFactory.buttonRow(create, back));
        return formCard("First administrator setup", "Shown only while the system has no active administrator.", adminForm);
    }

    /** A form card of fixed width, top-aligned, so short forms leave no empty space. */
    private static JComponent formCard(String title, String subtitle, FormGrid form) {
        JPanel card = UiFactory.card(title, subtitle, form);
        card.setBorder(BorderFactory.createEmptyBorder(28, 32, 24, 32));
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        holder.setPreferredSize(new Dimension(420, holder.getPreferredSize().height));
        return holder;
    }

    /** View step: collect raw values -> AuthController.signIn -> open the dashboard on success. */
    private void onSignInClicked() {
        String email = loginEmail.getText();
        char[] password = loginPassword.getPassword();
        UiTask.run(null, () -> controller.signIn(email, password), result -> {
            if (result.isSuccess()) {
                loginForm.clearErrors();
                onSignedIn.accept(result.getData());
            } else {
                loginForm.showErrors(result.getFieldErrors());
                showError(result.getMessage());
            }
        });
    }

    private void onRegisterClicked() {
        Role role = doctorRadio.isSelected() ? Role.DOCTOR : Role.PATIENT;
        String name = registerName.getText();
        String email = registerEmail.getText();
        char[] password = registerPassword.getPassword();
        char[] confirm = registerConfirm.getPassword();
        UiTask.run(null, () -> controller.register(name, email, password, confirm, role), result -> {
            if (result.isSuccess()) {
                registerForm.clearErrors();
                loginEmail.setText(email.trim().toLowerCase());
                registerName.setText(""); registerEmail.setText("");
                registerPassword.setText(""); registerConfirm.setText("");
                forms.show(formArea, "signin");
                showInfo(result.getMessage());
                Popup.success(this, "Account created", result.getMessage() + " You can sign in now.");
            } else {
                registerForm.showErrors(result.getFieldErrors());
                showError(result.getMessage());
            }
        });
    }

    private void onCreateAdminClicked() {
        String name = adminName.getText();
        String email = adminEmail.getText();
        char[] password = adminPassword.getPassword();
        char[] confirm = adminConfirm.getPassword();
        UiTask.run(null, () -> controller.createFirstAdmin(name, email, password, confirm), result -> handleAdminResult(result, email));
    }

    private void handleAdminResult(Result<Long> result, String email) {
        if (result.isSuccess()) {
            adminForm.clearErrors();
            loginEmail.setText(email.trim().toLowerCase());
            firstAdminButton.setVisible(false);
            forms.show(formArea, "signin");
            showInfo(result.getMessage());
            Popup.success(this, "Administrator created", result.getMessage() + " You can sign in now.");
        } else {
            adminForm.showErrors(result.getFieldErrors());
            showError(result.getMessage());
        }
    }

    private void showInfo(String message) { status.setText(message); status.setColors(Theme.SELECTED, Theme.NAVY); }
    private void showError(String message) { status.setText(message); status.setColors(Theme.ERROR_BG, Theme.ERROR); }
    private void clearStatus() { status.setText(" "); status.setColors(Theme.BACKGROUND, Theme.TEXT_MUTED); }

    /** Left side of the sign-in window: navy-to-blue gradient, logo, name and what PULSE offers. */
    private static final class BrandPanel extends JPanel {
        BrandPanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setPreferredSize(new Dimension(460, 10));
            setBorder(BorderFactory.createEmptyBorder(120, 56, 48, 48));
            PulseLogo logo = new PulseLogo(64);
            logo.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(logo);
            add(Box.createVerticalStrut(Theme.SPACE_L));
            add(left(UiFactory.label("PULSE", new java.awt.Font(Theme.FONT_FAMILY, java.awt.Font.BOLD, 44), Theme.TEXT_ON_DARK)));
            add(Box.createVerticalStrut(Theme.SPACE_XS));
            add(left(UiFactory.label("<html>Health Information and<br>Appointment System</html>", Theme.FONT_SECTION, Theme.SELECTED)));
            add(Box.createVerticalStrut(36));
            String[][] points = {
                    { "Find the right doctor", "Search by specialty, city, fee and free slots" },
                    { "Book in a few clicks", "Appointments and lab tests, with demo payment" },
                    { "Reports in one place", "Lab results and consultation history" },
            };
            for (String[] point : points) {
                add(left(feature(point[0], point[1])));
                add(Box.createVerticalStrut(Theme.SPACE_M));
            }
        }

        private static JComponent left(JComponent c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); return c; }

        private static JPanel feature(String title, String text) {
            JPanel row = new JPanel(new BorderLayout(14, 0));
            row.setOpaque(false);
            row.add(UiFactory.circleBadge("", new Color(255, 255, 255, 40), Theme.TEXT_ON_DARK, 14), BorderLayout.WEST);
            JPanel words = new JPanel();
            words.setOpaque(false);
            words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
            words.add(UiFactory.label(title, Theme.FONT_BODY_BOLD, Theme.TEXT_ON_DARK));
            words.add(UiFactory.label(text, Theme.FONT_SMALL, Theme.SELECTED));
            row.add(words, BorderLayout.CENTER);
            row.setMaximumSize(new Dimension(360, 40));
            return row;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, Theme.NAVY_DARK, getWidth(), getHeight(), Theme.PRIMARY));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(new Color(255, 255, 255, 18));                 // two soft circles for depth
            g.fillOval(getWidth() - 220, getHeight() - 260, 340, 340);
            g.fillOval(-120, -100, 260, 260);
            g.dispose();
        }
    }
}
