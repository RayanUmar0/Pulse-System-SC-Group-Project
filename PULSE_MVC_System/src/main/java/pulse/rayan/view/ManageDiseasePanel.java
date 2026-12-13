package pulse.rayan.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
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
import pulse.rayan.controller.DiseaseController;
import pulse.rayan.model.Disease;

/**
 * Rayan - Use case: Manage Disease Information (Administrator).
 * Call path: Save -> onSaveClicked() -> DiseaseController.saveDisease(...) -> Disease.insert / update
 * The diseases saved here fill the "Linked disease" dropdown of Online Diagnosis (Huzaifa).
 */
public class ManageDiseasePanel extends BasePanel {
    private final DiseaseController controller = new DiseaseController();
    private final DataTable table = new DataTable("ID", "Disease", "Related specialty", "Symptoms");
    private final FormGrid form = new FormGrid(2);
    private final UiFactory.Pill mode = new UiFactory.Pill("New disease", Theme.PRIMARY_TINT, Theme.NAVY);
    private final JTextField name = UiFactory.textField(80);
    private final JTextArea symptoms = UiFactory.textArea(2, 500);
    private final JTextArea causes = UiFactory.textArea(2, 500);
    private final JTextArea description = UiFactory.textArea(3, 1000);
    private final JTextArea treatment = UiFactory.textArea(2, 1000);
    private final LookupComboBox specialty = new LookupComboBox("No related specialty (optional)", true);
    private final JButton save = UiFactory.primaryButton("Add disease");
    private final Map<Long, Disease> shown = new HashMap<>();
    private long editingId = 0;

    public ManageDiseasePanel() {
        super("Manage Disease Information", "Add or update disease information that patients and doctors can read.");
        table.onSelect(this::onDiseaseSelected);
        addCard("Diseases", "Select a disease to update it", table);
        form.addFull(mode);
        form.addField("name", "Disease name", true, name, "2 to 80 characters, must be unique");
        form.addField("specialty", "Related specialty", false, specialty, "Pick or type one, e.g. Cardiologist");
        form.addField("symptoms", "Symptoms", true, symptoms, "e.g. fever, cough, body ache");
        form.addField("causes", "Causes", false, causes, "Optional");
        form.addField("description", "Description", true, description, "Short explanation (at least 3 characters)");
        form.addField("treatment", "Treatment information", false, treatment, "Optional");
        save.addActionListener(event -> onSaveClicked());
        JButton fresh = UiFactory.secondaryButton("New disease");
        fresh.addActionListener(event -> startNew());
        form.addFull(UiFactory.buttonRow(save, fresh));
        addCard("Disease details", "Patients and doctors read this in Disease Information", form);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadSpecialties, result -> {
            if (result.isSuccess()) specialty.setItems(result.getData());
            reload();
        });
    }

    private void reload() {
        UiTask.run(this, () -> controller.searchDiseases(""), result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (Disease d : result.getData()) {
                shown.put(d.getId(), d);
                rows.add(new Object[] { d.getId(), d.getName(), d.getSpecialtyName().isEmpty() ? "-" : d.getSpecialtyName(), d.getSymptoms() });
            }
            table.setRows(rows, "No disease information yet. Fill the form below and click Add disease.");
        });
    }

    private void onDiseaseSelected() {
        Disease d = shown.get(table.selectedId());
        if (d == null) return;
        editingId = d.getId();
        mode.setText("Editing disease " + d.getId());
        name.setText(d.getName());
        symptoms.setText(d.getSymptoms());
        causes.setText(d.getCauses());
        description.setText(d.getDescription());
        treatment.setText(d.getTreatment());
        specialty.selectByName(d.getSpecialtyName());
        save.setText("Update disease");
        form.clearErrors();
    }

    private void startNew() {
        editingId = 0;
        mode.setText("New disease");
        for (JTextArea area : new JTextArea[] { symptoms, causes, description, treatment }) area.setText("");
        name.setText("");
        specialty.setSelectedIndex(0);
        save.setText("Add disease");
        form.clearErrors();
    }

    /** "Admin confirms the information" (step 6) then saves. */
    private void onSaveClicked() {
        long id = editingId;
        String nameText = name.getText();
        if (!Popup.confirm(this, (id == 0 ? "Add this disease?" : "Update this disease?"),
                "\"" + nameText.trim() + "\" will be shown to patients and doctors in Disease Information.",
                id == 0 ? "Yes, add it" : "Yes, update it", false)) return;
        String symptomsText = symptoms.getText();
        String causesText = causes.getText();
        String descriptionText = description.getText();
        String treatmentText = treatment.getText();
        String specialtyText = specialty.selectedText();
        UiTask.run(this, () -> controller.saveDisease(id, nameText, symptomsText, causesText, descriptionText, treatmentText,
                specialtyText), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, id == 0 ? "Disease added" : "Disease updated");
            if (result.isSuccess()) { startNew(); onShow(); }
        });
    }
}
