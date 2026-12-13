package pulse.mujeeb.view;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import pulse.common.model.LookupItem;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.DatePicker;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.UiTask;
import pulse.mujeeb.controller.UploadLabResultController;
import pulse.mujeeb.model.LabTestRecord;

/**
 * Mujeeb - Use case: Upload Lab Test Results (Lab Technician).
 * Call path: Find  -> onFindClicked()   -> UploadLabResultController.findRecords(patientId)
 *            Upload-> onUploadClicked() -> UploadLabResultController.uploadResult(...) -> LabResult.insert(...)
 */
public class UploadLabResultPanel extends BasePanel {
    private final UploadLabResultController controller = new UploadLabResultController();
    private final DataTable waiting = new DataTable("Record ID", "Patient ID", "Patient", "Test", "Test date");
    private final FormGrid form = new FormGrid(1);
    private final JTextField patientId = UiFactory.textField(9);
    private final LookupComboBox record = new LookupComboBox("Select a lab test record", false);
    private final JLabel recordDetails = UiFactory.hint("Patient name, test name and test date appear here.");
    private final DatePicker reportDate = new DatePicker(LocalDate.now());
    private final JLabel fileLabel = UiFactory.label("No file chosen");
    private final List<LabTestRecord> foundRecords = new ArrayList<>();
    private Path chosenFile;
    private long recordToSelect;

    public UploadLabResultPanel() {
        super("Upload Lab Test Results", "Upload a patient's report for a test booked at your laboratory.");
        waiting.onSelect(() -> {                     // one click fills the patient and the record
            if (waiting.selectedId() == 0) return;
            patientId.setText(waiting.selectedValue(1));
            recordToSelect = waiting.selectedId();
            onFindClicked();
        });

        JButton find = UiFactory.secondaryButton("Find records");
        find.addActionListener(event -> onFindClicked());
        JPanel patientRow = UiFactory.optionRow(patientId, find);

        record.addActionListener(event -> showRecordDetails());
        JButton choose = UiFactory.secondaryButton("Choose file...");
        choose.addActionListener(event -> onChooseFileClicked());
        JPanel fileRow = UiFactory.optionRow(choose, fileLabel);

        form.addField("patientId", "Patient ID", true, patientRow, "Number, e.g. 11, or click a row in the list");
        form.addField("record", "Lab test record", true, record, "Booked tests of this patient at your laboratory");
        form.addFull(recordDetails);
        form.addField("reportDate", "Report date", true, reportDate, "Not in the future, not before the test date");
        form.addField("file", "Report file", true, fileRow, "PDF, PNG or JPG, at most 5 MB");
        JButton upload = UiFactory.primaryButton("Upload");
        upload.addActionListener(event -> onUploadClicked());
        form.addFull(UiFactory.buttonRow(upload));
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Waiting for a report", "Booked tests of your laboratory. Click one to fill the form.", waiting),
                UiFactory.card("Upload a report", null, form) }, 3, 2);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadWaitingForMyLab, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); waiting.showMessage(result.getMessage()); return; }
            List<Object[]> rows = new ArrayList<>();
            for (LabTestRecord r : result.getData()) {
                rows.add(new Object[] { r.getId(), r.getPatientId(), r.getPatientName(), r.getTestName(), r.getTestDate() });
            }
            waiting.setRows(rows, "No test is waiting for a report. New patient bookings appear here.");
        });
    }

    private void onFindClicked() {
        String id = patientId.getText();
        UiTask.run(this, () -> controller.findRecords(id), result -> {
            form.showErrors(result.getFieldErrors());
            showResult(result);
            foundRecords.clear();
            List<LookupItem> items = new ArrayList<>();
            if (result.isSuccess()) {
                foundRecords.addAll(result.getData());
                for (LabTestRecord r : result.getData()) {
                    items.add(new LookupItem(r.getId(), "#" + r.getId() + "  " + r.getTestName() + " - " + r.getTestDate()));
                }
            }
            record.setItems(items);
            if (recordToSelect > 0) { record.selectById(recordToSelect); recordToSelect = 0; }
            showRecordDetails();
        });
    }

    /** Step 4: system displays the patient name, test name and test date of the selected record. */
    private void showRecordDetails() {
        long id = record.selectedId();
        for (LabTestRecord r : foundRecords) {
            if (r.getId() == id) {
                recordDetails.setText("<html>Patient: <b>" + r.getPatientName() + "</b><br>Test: " + r.getTestName()
                        + " (" + r.getLabName() + ")<br>Test date: " + r.getTestDate() + "</html>");
                return;
            }
        }
        recordDetails.setText("Patient name, test name and test date appear here.");
    }

    private void onChooseFileClicked() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Reports (PDF, PNG, JPG)", "pdf", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            chosenFile = file.toPath();
            fileLabel.setText(file.getName() + "  (" + Math.max(1, file.length() / 1024) + " KB)");
        }
    }

    private void onUploadClicked() {
        String id = patientId.getText();
        long recordId = record.selectedId();
        LocalDate date = reportDate.getDate();
        Path file = chosenFile;
        UiTask.run(this, () -> controller.uploadResult(id, recordId, date, file), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Report uploaded");
            if (result.isSuccess()) {
                chosenFile = null;
                fileLabel.setText("No file chosen");
                record.setItems(new ArrayList<>());
                foundRecords.clear();
                showRecordDetails();
                onShow();
                showSuccess(result.getMessage());
            }
        });
    }
}
