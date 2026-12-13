package pulse.huzaifa.view;

import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JTextField;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DatePicker;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.UiTask;
import pulse.huzaifa.controller.PatientProfileController;
import pulse.huzaifa.model.PatientProfile;

/**
 * Huzaifa - Use case: Manage Patient Profile (Patient).
 * Call path: Save -> onSaveClicked() -> PatientProfileController.saveProfile(...) -> PatientProfile.update(...)
 */
public class PatientProfilePanel extends BasePanel {
    private final PatientProfileController controller = new PatientProfileController();
    private final FormGrid form = new FormGrid();
    private final JTextField name = UiFactory.textField(100);
    private final JTextField email = UiFactory.textField(150);
    private final JTextField contact = UiFactory.textField(12);
    private final DatePicker dateOfBirth = new DatePicker(LocalDate.now().minusYears(20));
    private final JTextField address = UiFactory.textField(120);
    private final javax.swing.JLabel summary = UiFactory.label("");
    private final LookupComboBox city = new LookupComboBox("Select or type a city", true);

    public PatientProfilePanel() {
        super("My Profile", "Keep your personal details up to date. Doctors and labs use them for your bookings.");
        email.setEditable(false);
        email.setBackground(pulse.common.theme.Theme.DISABLED_BG);
        form.addField("name", "Full name", true, name, "Letters only, e.g. Ali Raza");
        form.addField("email", "Email", false, email, "Sign-in email (only an administrator can change it)");
        form.addField("contact", "Contact number", true, contact, "Format 03XX-XXXXXXX");
        form.addField("dob", "Date of birth", true, dateOfBirth, "In the past (YYYY-MM-DD)");
        form.addField("address", "Address", true, address, "House / street / area");
        form.addField("city", "City", true, city, "Pick a city or type a new one");
        JButton save = UiFactory.primaryButton("Save profile");
        save.addActionListener(event -> onSaveClicked());
        JButton cancel = UiFactory.secondaryButton("Cancel changes");
        cancel.addActionListener(event -> onShow());
        form.addFull(UiFactory.buttonRow(save, cancel));
        summary.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Personal details", "Doctors and laboratories use these details for your bookings.", form),
                UiFactory.card("Summary", null, summary) }, 2, 1);
    }

    @Override
    public void onShow() {
        form.clearErrors();
        UiTask.run(this, controller::loadCities, cities -> {
            if (cities.isSuccess()) city.setItems(cities.getData());
            UiTask.run(this, controller::loadMyProfile, result -> {
                if (!result.isSuccess()) { showError(result.getMessage()); return; }
                fill(result.getData());
                showSuccess(result.getMessage());
            });
        });
    }

    private void fill(PatientProfile profile) {
        name.setText(profile.getFullName());
        email.setText(profile.getEmail());
        contact.setText(profile.getContactNumber() == null ? "" : profile.getContactNumber());
        if (profile.getDateOfBirth() != null) dateOfBirth.setDate(profile.getDateOfBirth());
        address.setText(profile.getAddressLine() == null ? "" : profile.getAddressLine());
        city.selectByName(profile.getCity());
        String age = profile.getDateOfBirth() == null ? "not set"
                : java.time.Period.between(profile.getDateOfBirth(), LocalDate.now()).getYears() + " years";
        summary.setText("<html><div style='width:230px'><b style='font-size:13px'>" + profile.getFullName() + "</b><br>"
                + profile.getEmail() + "<br><br>Age: " + age + "<br>City: "
                + (profile.getCity() == null || profile.getCity().isBlank() ? "not set" : profile.getCity())
                + "<br>Contact: " + (profile.getContactNumber() == null ? "not set" : profile.getContactNumber())
                + "</div></html>");
    }

    private void onSaveClicked() {
        String nameText = name.getText();
        String contactText = contact.getText();
        LocalDate dob = dateOfBirth.getDate();
        String addressText = address.getText();
        String cityText = city.selectedText();
        UiTask.run(this, () -> controller.saveProfile(nameText, contactText, dob, addressText, cityText), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Profile saved");
            if (result.isSuccess()) fill(result.getData());
        });
    }
}
