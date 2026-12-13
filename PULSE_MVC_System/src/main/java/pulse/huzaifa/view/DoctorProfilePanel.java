package pulse.huzaifa.view;

import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.UiTask;
import pulse.huzaifa.controller.DoctorProfileController;
import pulse.huzaifa.model.DoctorProfile;

/**
 * Huzaifa - Use case: Manage Doctor Profile (Doctor).
 * Call path: Save button -> onSaveClicked() -> DoctorProfileController.saveProfile(...) -> DoctorProfile.update(...)
 * Specialty and City are editable dropdowns: a new value typed here is added to the database for everyone.
 */
public class DoctorProfilePanel extends BasePanel {
    private final DoctorProfileController controller = new DoctorProfileController();
    private final FormGrid form = new FormGrid();
    private final LookupComboBox specialty = new LookupComboBox("Select or type a specialty", true);
    private final JTextArea qualifications = UiFactory.textArea(2, 200);
    private final JTextField experience = UiFactory.textField(2);
    private final JTextField address = UiFactory.textField(120);
    private final LookupComboBox city = new LookupComboBox("Select or type a city", true);
    private final JTextField contact = UiFactory.textField(12);
    private final JTextField fee = UiFactory.textField(10);
    private final javax.swing.JLabel preview = UiFactory.label("");

    public DoctorProfilePanel() {
        super("My Doctor Profile", "Patients see these details when they search for a doctor.");
        form.addField("specialty", "Specialty", true, specialty, "Pick one or type a new one, e.g. Sports Medicine");
        form.addField("city", "Clinic city", true, city, "Pick a city or type a new one");
        form.addField("address", "Clinic address", true, address, "e.g. Blue Area, Plot 12");
        form.addField("contact", "Contact number", true, contact, "Format 03XX-XXXXXXX");
        form.addField("experience", "Experience (years)", true, experience, "Whole number from 0 to 60");
        form.addField("fee", "Consultation fee (Rs.)", true, fee, "Greater than 0, e.g. 1500");
        form.addField("qualifications", "Qualifications", true, qualifications, "e.g. MBBS, FCPS (Dermatology)");
        JButton save = UiFactory.primaryButton("Save profile");
        save.addActionListener(event -> onSaveClicked());
        JButton cancel = UiFactory.secondaryButton("Cancel changes");
        cancel.addActionListener(event -> onShow());
        form.addFull(UiFactory.buttonRow(save, cancel));
        preview.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Professional details", "A new specialty or city you type is added to every dropdown.", form),
                UiFactory.card("How patients see you", "Updates when you save", preview) }, 2, 1);
    }

    /** Loads both dropdowns from the database, then the saved profile (alternate 3: Cancel reloads it). */
    @Override
    public void onShow() {
        form.clearErrors();
        UiTask.run(this, controller::loadSpecialties, specialties -> {
            if (specialties.isSuccess()) specialty.setItems(specialties.getData());
            UiTask.run(this, controller::loadCities, cities -> {
                if (cities.isSuccess()) city.setItems(cities.getData());
                UiTask.run(this, controller::loadMyProfile, result -> {
                    if (!result.isSuccess()) { showError(result.getMessage()); return; }
                    fill(result.getData());
                    showSuccess(result.getMessage());
                });
            });
        });
    }

    private void fill(DoctorProfile profile) {
        specialty.selectByName(profile.getSpecialtyName());
        qualifications.setText(profile.getQualifications() == null ? "" : profile.getQualifications());
        experience.setText(profile.getExperienceYears() == null ? "" : String.valueOf(profile.getExperienceYears()));
        address.setText(profile.getAddressLine() == null ? "" : profile.getAddressLine());
        city.selectByName(profile.getCity());
        contact.setText(profile.getContactNumber() == null ? "" : profile.getContactNumber());
        fee.setText(profile.getConsultationFee() == null || profile.getConsultationFee().signum() == 0
                ? "" : profile.getConsultationFee().toPlainString());
        preview.setText("<html><div style='width:230px'><b style='font-size:13px'>Dr. " + profile.getFullName() + "</b><br>"
                + text(profile.getSpecialtyName(), "Specialty not set") + "<br><br>"
                + text(profile.getQualifications(), "Qualifications not set") + "<br>"
                + (profile.getExperienceYears() == null ? "Experience not set" : profile.getExperienceYears() + " years experience") + "<br>"
                + text(profile.getAddressLine(), "Address not set") + ", " + text(profile.getCity(), "-") + "<br>"
                + "Fee: <b>" + (fee.getText().isBlank() ? "not set" : "Rs. " + fee.getText()) + "</b><br><br>"
                + (profile.isComplete() ? "Your profile is complete: patients can find and book you."
                                        : "<font color='#B3261E'>Profile incomplete: patients cannot find you yet.</font>")
                + "</div></html>");
    }

    private static String text(String value, String whenEmpty) {
        return value == null || value.isBlank() ? whenEmpty : value;
    }

    /** View collects the raw text of every field and hands it to the Controller. */
    private void onSaveClicked() {
        String specialtyText = specialty.selectedText();
        String qualificationsText = qualifications.getText();
        String experienceText = experience.getText();
        String addressText = address.getText();
        String cityText = city.selectedText();
        String contactText = contact.getText();
        String feeText = fee.getText();
        UiTask.run(this, () -> controller.saveProfile(specialtyText, qualificationsText, experienceText,
                addressText, cityText, contactText, feeText), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Profile saved");
            if (result.isSuccess()) onShow();
        });
    }
}
