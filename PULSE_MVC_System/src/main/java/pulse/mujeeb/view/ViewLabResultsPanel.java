package pulse.mujeeb.view;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import pulse.common.db.DbErrors;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.UiTask;
import pulse.mujeeb.controller.ViewLabResultsController;
import pulse.mujeeb.model.LabResult;

/**
 * Mujeeb - Use case: View Lab Test Results (Patient: own results; Doctor: results of own patients only).
 * Call path: onShow() / "Show results" button -> loadResults() -> ViewLabResultsController.loadResults(...) -> LabResult.findByPatient
 *            Open report -> onOpenClicked() -> ViewLabResultsController.openReport(id) -> file opened read-only
 */
public class ViewLabResultsPanel extends BasePanel {
    private final ViewLabResultsController controller = new ViewLabResultsController();
    private final boolean doctorMode;
    private final FormGrid patientForm = new FormGrid();
    private final LookupComboBox patient = new LookupComboBox("Select a patient", false);
    private final DataTable table = new DataTable("Result ID", "Patient", "Test", "Laboratory", "Report date", "File");

    public ViewLabResultsPanel(boolean doctorMode) {
        super(doctorMode ? "Patient Lab Results" : "My Lab Results",
                doctorMode ? "Reports of patients who have an appointment with you." : "Reports uploaded by the laboratory for your tests.");
        this.doctorMode = doctorMode;
        if (doctorMode) {
            JButton show = UiFactory.primaryButton("Show results");
            show.addActionListener(event -> loadResults());
            patientForm.addField("patient", "Patient", true, UiFactory.optionRow(patient, show),
                    "Only patients who booked an appointment with you are listed");
            addCard("Choose a patient", patientForm);
        }
        JButton open = UiFactory.primaryButton("Open selected report");
        open.addActionListener(event -> onOpenClicked());
        JPanel body = new JPanel(new java.awt.BorderLayout(0, Theme.SPACE_M));
        body.add(table, java.awt.BorderLayout.CENTER);
        body.add(UiFactory.buttonRow(open), java.awt.BorderLayout.SOUTH);
        addCard("Lab test results", "Select a report, then open it. Reports open read-only.", body);
        table.showMessage(doctorMode ? "Select a patient and click Show results." : "Loading your results...");
    }

    @Override
    public void onShow() {
        if (doctorMode) {
            UiTask.run(this, controller::loadMyPatients, result -> {
                if (!result.isSuccess()) { showError(result.getMessage()); return; }
                patient.setItems(result.getData());
                if (result.getData().isEmpty()) table.showMessage("You have no booked patients yet, so there are no results you may view.");
            });
        } else {
            loadResults();
        }
    }

    private void loadResults() {
        long patientId = doctorMode ? patient.selectedId() : 0;
        UiTask.run(this, () -> controller.loadResults(patientId), result -> {
            showResult(result);
            if (!result.isSuccess()) { table.showMessage(result.getMessage()); return; }
            List<Object[]> rows = new ArrayList<>();
            for (LabResult r : result.getData()) {
                rows.add(new Object[] { r.getId(), r.getPatientName(), r.getTestName(), r.getLabName(), r.getReportDate(), r.getFileName() });
            }
            table.setRows(rows, SessionContext.hasRole(Role.DOCTOR)
                    ? "No lab test results available for this patient."
                    : "No lab test results available. Book a test in Search Lab Tests; the report appears here once the lab uploads it.");
        });
    }

    /** Writes the report to a temporary file and opens it with the computer's default viewer. */
    private void onOpenClicked() {
        long resultId = table.selectedId();
        UiTask.run(this, () -> controller.openReport(resultId), result -> {
            showResult(result);
            if (!result.isSuccess()) return;
            LabResult report = result.getData();
            try {
                String suffix = report.getFileName().contains(".") ? report.getFileName().substring(report.getFileName().lastIndexOf('.')) : ".pdf";
                Path temp = Files.createTempFile("pulse-report-", suffix);
                Files.write(temp, report.getContent());
                temp.toFile().deleteOnExit();
                if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(temp.toFile());
                showSuccess("Report " + report.getTestName() + " (" + report.getReportDate() + ") opened.");
            } catch (IOException | UnsupportedOperationException exception) {
                DbErrors.log(exception);
                showError("The report could not be opened on this computer.");
            }
        });
    }
}
