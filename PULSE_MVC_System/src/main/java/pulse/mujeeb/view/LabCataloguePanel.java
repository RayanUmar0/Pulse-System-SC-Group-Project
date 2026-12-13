package pulse.mujeeb.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.UiTask;
import pulse.mujeeb.controller.LabCatalogueController;
import pulse.mujeeb.model.LabTest;

/**
 * Mujeeb - Admin: Lab Test Catalogue (supports Search for Lab Test).
 * Call path: Save -> onSaveClicked() -> LabCatalogueController.saveTest(...) -> LabTest.insert / update
 * Category is an editable dropdown: a typed new category is added to test_category and shows up in the patient filter.
 */
public class LabCataloguePanel extends BasePanel {
    private final LabCatalogueController controller = new LabCatalogueController();
    private final DataTable table = new DataTable("ID", "Test", "Category", "Laboratory", "City", "Price (Rs.)", "Available");
    private final FormGrid form = new FormGrid(1);
    private final UiFactory.Pill mode = new UiFactory.Pill("New test", Theme.PRIMARY_TINT, Theme.NAVY);
    private final LookupComboBox lab = new LookupComboBox("Select a laboratory", false);
    private final JTextField testName = UiFactory.textField(80);
    private final LookupComboBox category = new LookupComboBox("Select or type a category", true);
    private final JTextField price = UiFactory.textField(10);
    private final JTextArea preparation = UiFactory.textArea(3, 500);
    private final JCheckBox available = UiFactory.checkBox("Patients can book this test", true);
    private final JButton save = UiFactory.primaryButton("Add test");
    private final Map<Long, LabTest> shown = new HashMap<>();
    private long editingId = 0;

    public LabCataloguePanel() {
        super("Lab Test Catalogue", "Tests offered by each laboratory. Patients search this list.");
        table.onSelect(this::onTestSelected);
        form.addFull(mode);
        form.addField("lab", "Laboratory", true, lab, "Active laboratories (add them in Laboratories)");
        form.addField("name", "Test name", true, testName, "2 to 80 characters, e.g. Vitamin D");
        form.addField("category", "Category", true, category, "Pick one or type a new one, e.g. Hormones");
        form.addField("price", "Price (Rs.)", true, price, "Greater than 0, e.g. 1500.00");
        form.addField("preparation", "Preparation", false, preparation, "e.g. Fast for 8 hours (optional)");
        form.addField("available", "Availability", true, available, "Untick to show it as unavailable");
        save.addActionListener(event -> onSaveClicked());
        JButton fresh = UiFactory.secondaryButton("New test");
        fresh.addActionListener(event -> startNew());
        form.addFull(UiFactory.buttonRow(save, fresh));
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Lab tests", "Select a test to edit it", table),
                UiFactory.card("Test details", null, form) }, 3, 2);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadActiveLaboratories, labs -> {
            if (labs.isSuccess()) lab.setItems(labs.getData());
            UiTask.run(this, controller::loadCategories, categories -> {
                if (categories.isSuccess()) category.setItems(categories.getData());
                reload();
            });
        });
    }

    private void reload() {
        UiTask.run(this, controller::loadTests, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (LabTest t : result.getData()) {
                shown.put(t.getId(), t);
                rows.add(new Object[] { t.getId(), t.getTestName(), t.getCategoryName(), t.getLabName(), t.getCity(),
                        t.getPrice().toPlainString(), t.isAvailable() ? "Yes" : "No" });
            }
            table.setRows(rows, "No lab tests yet. Fill the form and click Add test.");
        });
    }

    private void onTestSelected() {
        LabTest t = shown.get(table.selectedId());
        if (t == null) return;
        editingId = t.getId();
        mode.setText("Editing test " + t.getId());
        lab.selectById(t.getLabId());
        testName.setText(t.getTestName());
        category.selectByName(t.getCategoryName());
        price.setText(t.getPrice().toPlainString());
        preparation.setText(t.getPreparation());
        available.setSelected(t.isAvailable());
        save.setText("Save changes");
        form.clearErrors();
    }

    private void startNew() {
        editingId = 0;
        mode.setText("New test");
        lab.setSelectedIndex(0);
        testName.setText("");
        category.setSelectedIndex(0);
        price.setText("");
        preparation.setText("");
        available.setSelected(true);
        save.setText("Add test");
        form.clearErrors();
    }

    private void onSaveClicked() {
        long id = editingId;
        long labId = lab.selectedId();
        String name = testName.getText();
        String categoryText = category.selectedText();
        String priceText = price.getText();
        String preparationText = preparation.getText();
        boolean isAvailable = available.isSelected();
        UiTask.run(this, () -> controller.saveTest(id, labId, name, categoryText, priceText, preparationText, isAvailable), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, id == 0 ? "Lab test added" : "Lab test updated");
            if (result.isSuccess()) { startNew(); onShow(); }
        });
    }
}
