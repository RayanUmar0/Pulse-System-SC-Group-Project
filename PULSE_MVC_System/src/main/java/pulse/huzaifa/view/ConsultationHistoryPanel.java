package pulse.huzaifa.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JLabel;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.UiTask;
import pulse.huzaifa.controller.OnlineDiagnosisController;
import pulse.huzaifa.model.Consultation;

/**
 * Huzaifa - Consultation history (part of Online Diagnosis): the patient sees prescriptions made available
 * to them; the doctor sees consultations they recorded. Linked to appointments by appointment ID.
 * Call path: onShow() -> OnlineDiagnosisController.loadHistory() -> Consultation.findHistoryOf...()
 */
public class ConsultationHistoryPanel extends BasePanel {
    private final OnlineDiagnosisController controller = new OnlineDiagnosisController();
    private final DataTable table = new DataTable("Appt ID", "Date", "Patient", "Doctor", "Status", "Diagnosis", "Prescription");
    private final JLabel details = UiFactory.label("Select a consultation to read all its details.");
    private final Map<Long, Consultation> shown = new HashMap<>();

    public ConsultationHistoryPanel() {
        super("Consultation History", "Saved consultations, diagnoses and prescriptions.");
        table.onSelect(this::onSelected);
        details.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Consultations", "Select one to read all its details", table),
                UiFactory.card("Details", null, details) }, 2, 1);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadHistory, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (Consultation c : result.getData()) {
                shown.put(c.getAppointmentId(), c);
                rows.add(new Object[] { c.getAppointmentId(), c.getDate(), c.getPatientName(), "Dr. " + c.getDoctorName(),
                        c.getStatus(), c.getDiagnosis().isEmpty() ? "-" : c.getDiagnosis(),
                        c.getMedicine().isEmpty() ? "-" : c.getMedicine() });
            }
            String empty = SessionContext.hasRole(Role.DOCTOR)
                    ? "No consultation recorded yet. Open Online Diagnosis, select an appointment and click Save and Complete."
                    : "No consultation yet. Book an ONLINE appointment; after the doctor completes it, it appears here.";
            table.setRows(rows, empty);
            showSuccess(result.getMessage());
        });
    }

    private void onSelected() {
        Consultation c = shown.get(table.selectedId());
        if (c == null) return;
        details.setText("<html><div style='width:250px'><b>" + c.getDate() + " " + c.getTime() + "</b><br>Dr. " + c.getDoctorName() + " with " + c.getPatientName()
                + "<br><br>Attendance: " + c.getAttendance() + "<br>Status: " + c.getStatus()
                + "<br><br>Symptoms: " + dash(c.getSymptoms()) + "<br>Diagnosis: " + dash(c.getDiagnosis())
                + "<br>Linked disease: " + dash(c.getDiseaseName()) + "<br>Advice: " + dash(c.getAdvice())
                + "<br>Prescription: " + dash(c.getMedicine()) + (c.getInstructions().isEmpty() ? "" : " - " + c.getInstructions())
                + "</div></html>");
    }

    private String dash(String text) { return text == null || text.isEmpty() ? "-" : text; }
}
