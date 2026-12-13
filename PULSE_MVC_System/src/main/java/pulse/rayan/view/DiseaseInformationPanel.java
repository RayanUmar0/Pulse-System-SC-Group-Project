package pulse.rayan.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.UiTask;
import pulse.rayan.controller.DiseaseController;
import pulse.rayan.model.Disease;

/**
 * Rayan - Disease Information, read-only view for Patients and Doctors (data managed by the admin).
 * Call path: Search -> onSearchClicked() -> DiseaseController.searchDiseases(text) -> Disease.search(text)
 */
public class DiseaseInformationPanel extends BasePanel {
    private final DiseaseController controller = new DiseaseController();
    private final FormGrid form = new FormGrid(1);
    private final JTextField search = UiFactory.textField(80);
    private final DataTable table = new DataTable("ID", "Disease", "Related specialty", "Symptoms");
    private final JLabel details = UiFactory.label("Select a disease to read about it.");
    private final Map<Long, Disease> shown = new HashMap<>();

    public DiseaseInformationPanel() {
        super("Disease Information", "General information only. Always consult a doctor for diagnosis.");
        JButton go = UiFactory.primaryButton("Search");
        go.addActionListener(event -> onSearchClicked());
        search.addActionListener(event -> onSearchClicked());
        form.addField("search", "Disease or symptom", false, UiFactory.optionRow(search, go), "e.g. fever, migraine. Leave blank to list all");
        addCard("Search", form);
        table.onSelect(this::onSelected);
        details.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Diseases", "Select one to read about it", table),
                UiFactory.card("Details", null, details) }, 3, 2);
    }

    @Override
    public void onShow() { onSearchClicked(); }

    private void onSearchClicked() {
        String text = search.getText();
        UiTask.run(this, () -> controller.searchDiseases(text), result -> {
            form.showErrors(result.getFieldErrors());
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (Disease d : result.getData()) {
                shown.put(d.getId(), d);
                rows.add(new Object[] { d.getId(), d.getName(), d.getSpecialtyName().isEmpty() ? "-" : d.getSpecialtyName(), d.getSymptoms() });
            }
            table.setRows(rows, "No disease matches \"" + text.trim() + "\". Try another word or clear the search.");
        });
    }

    private void onSelected() {
        Disease d = shown.get(table.selectedId());
        if (d == null) return;
        details.setText("<html><div style='width:260px'><b>" + d.getName() + "</b>" + (d.getSpecialtyName().isEmpty() ? "" : " - see a " + d.getSpecialtyName())
                + "<br>Symptoms: " + d.getSymptoms() + "<br>Causes: " + dash(d.getCauses())
                + "<br>About: " + d.getDescription() + "<br>Treatment: " + dash(d.getTreatment()) + "</div></html>");
    }

    private String dash(String text) { return text == null || text.isBlank() ? "-" : text; }
}
