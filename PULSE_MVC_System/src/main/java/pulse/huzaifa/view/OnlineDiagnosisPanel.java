package pulse.huzaifa.view;

import java.util.ArrayList;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.huzaifa.controller.OnlineDiagnosisController;
import pulse.huzaifa.model.Consultation;

/**
 * Huzaifa - Use case: Online Diagnosis (Doctor).
 * Call path: select appointment -> onAppointmentSelected() -> loadAppointment(id);
 *            Save and Complete -> onSaveClicked() -> OnlineDiagnosisController.saveConsultation(...)
 *            -> Consultation.save(...) (consultation + disease link + prescription + appointment status)
 */
public class OnlineDiagnosisPanel extends BasePanel {
    private final OnlineDiagnosisController controller = new OnlineDiagnosisController();
    private final DataTable appointments = new DataTable("ID", "Date", "Time", "Patient", "Appointment", "Consultation");
    private final JLabel selected = UiFactory.label("Select an online appointment in the list above.");
    private final FormGrid form = new FormGrid();
    private final JRadioButton present = UiFactory.radio("Patient joined (present)");
    private final JRadioButton absent = UiFactory.radio("Patient did not join");
    private final JTextArea symptoms = UiFactory.textArea(3, 500);
    private final JTextArea diagnosis = UiFactory.textArea(3, 1000);
    private final JTextArea advice = UiFactory.textArea(2, 1000);
    private final LookupComboBox disease = new LookupComboBox("No linked disease (optional)", false);
    private final JTextField medicine = UiFactory.textField(100);
    private final JTextField instructions = UiFactory.textField(500);
    private final JButton save = UiFactory.primaryButton("Save and Complete");
    private long appointmentId;

    public OnlineDiagnosisPanel() {
        super("Online Diagnosis", "Record the consultation of an online appointment: attendance, diagnosis and an optional prescription.");
        appointments.onSelect(this::onAppointmentSelected);
        addCard("My online appointments", "Select one to record or view its consultation", appointments);

        ButtonGroup attendance = new ButtonGroup();
        attendance.add(present);
        attendance.add(absent);
        present.setSelected(true);
        present.addActionListener(event -> updateEnabledFields());
        absent.addActionListener(event -> updateEnabledFields());
        JPanel attendanceRow = UiFactory.optionRow(present, absent);

        form.addFull(selected);
        form.addField("attendance", "Attendance", true, attendanceRow, "Did the patient join the consultation?");
        form.addField("disease", "Linked disease", false, disease, "From Disease Information (optional)");
        form.addField("symptoms", "Patient symptoms", true, symptoms, "What the patient explained (at least 3 characters)");
        form.addField("diagnosis", "Diagnosis", true, diagnosis, "Your diagnosis (at least 3 characters)");
        form.addField("advice", "Advice", false, advice, "Optional advice for the patient");
        form.addField("medicine", "Prescription medicine", false, medicine, "Optional, e.g. Paracetamol 500 mg");
        form.addField("instructions", "Directions", false, instructions, "Needed when a medicine is entered");
        save.addActionListener(event -> onSaveClicked());
        form.addFull(UiFactory.buttonRow(save));
        addCard("Consultation", "Attendance, diagnosis and an optional prescription", form);
        setFormEnabled(false);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadDiseases, diseases -> {
            if (diseases.isSuccess()) disease.setItems(diseases.getData());
            reloadAppointments();
        });
    }

    private void reloadAppointments() {
        UiTask.run(this, controller::loadMyOnlineAppointments, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            List<Object[]> rows = new ArrayList<>();
            for (Consultation c : result.getData()) {
                String state = c.getStatus().isEmpty() ? "Not started" : c.getStatus();
                rows.add(new Object[] { c.getAppointmentId(), c.getDate(), c.getTime(), c.getPatientName(),
                        c.getAppointmentStatus(), state });
            }
            appointments.setRows(rows, "No online appointments yet. Patients book ONLINE appointments from your free "
                    + "slots; add slots in Define Schedule.");
            appointmentId = 0;
            selected.setText("Select an online appointment in the list above.");
            setFormEnabled(false);
        });
    }

    private void onAppointmentSelected() {
        long id = appointments.selectedId();
        if (id == 0) return;
        UiTask.run(this, () -> controller.loadAppointment(id), result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            Consultation c = result.getData();
            appointmentId = c.getAppointmentId();
            selected.setText("<html><b>Appointment " + c.getAppointmentId() + "</b> with " + c.getPatientName()
                    + " on " + c.getDate() + " at " + c.getTime() + " (" + c.getAppointmentStatus() + ")</html>");
            symptoms.setText(c.getSymptoms());
            diagnosis.setText(c.getDiagnosis());
            advice.setText(c.getAdvice());
            disease.selectById(c.getDiseaseId());
            medicine.setText(c.getMedicine());
            instructions.setText(c.getInstructions());
            present.setSelected(!"ABSENT".equals(c.getAttendance()));
            absent.setSelected("ABSENT".equals(c.getAttendance()));
            boolean editable = !"COMPLETED".equals(c.getStatus()) && "CONFIRMED".equals(c.getAppointmentStatus());
            setFormEnabled(editable);
            if (editable) showSuccess("Join the consultation with the patient, then record it and click Save and Complete.");
            else showSuccess("This consultation is already completed. Details are shown read-only.");
        });
    }

    private void onSaveClicked() {
        long id = appointmentId;
        boolean isPresent = present.isSelected();
        String symptomsText = symptoms.getText();
        String diagnosisText = diagnosis.getText();
        String adviceText = advice.getText();
        long diseaseId = disease.selectedId();
        String medicineText = medicine.getText();
        String instructionsText = instructions.getText();
        if (id > 0 && !Popup.confirm(this, "Save and complete?", isPresent
                ? "The consultation and prescription are saved and the patient can read them. It cannot be edited afterwards."
                : "The patient is marked absent and the consultation is saved as INCOMPLETE.", "Yes, save", false)) return;
        UiTask.run(this, () -> controller.saveConsultation(id, isPresent, symptomsText, diagnosisText, adviceText,
                diseaseId, medicineText, instructionsText), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Consultation saved");
            if (result.isSuccess()) reloadAppointments();
        });
    }

    private void setFormEnabled(boolean enabled) {
        present.setEnabled(enabled);
        absent.setEnabled(enabled);
        save.setEnabled(enabled);
        disease.setEnabled(enabled);
        updateEnabledFields();
        if (!enabled) {
            for (JTextArea area : new JTextArea[] { symptoms, diagnosis, advice }) area.setEditable(false);
            medicine.setEditable(false);
            instructions.setEditable(false);
        }
    }

    /** Diagnosis fields are only needed when the patient attended. */
    private void updateEnabledFields() {
        boolean on = save.isEnabled() && present.isSelected();
        for (JTextArea area : new JTextArea[] { symptoms, diagnosis, advice }) {
            area.setEditable(on);
            area.setBackground(on ? Theme.SURFACE : Theme.DISABLED_BG);
        }
        medicine.setEditable(on);
        instructions.setEditable(on);
        disease.setEnabled(on);
    }
}
