package pulse.mujeeb.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JTextField;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.mujeeb.controller.LabCatalogueController;
import pulse.mujeeb.model.Laboratory;

/**
 * Mujeeb - Admin: Laboratories. Lab technicians are assigned to one of these; tests belong to them.
 * Call path: Save -> onSaveClicked() -> LabCatalogueController.saveLaboratory(...) -> Laboratory.insert / update
 */
public class LaboratoriesPanel extends BasePanel {
    private final LabCatalogueController controller = new LabCatalogueController();
    private final DataTable table = new DataTable("ID", "Laboratory", "Address", "City", "Contact", "Status");
    private final FormGrid form = new FormGrid(1);
    private final UiFactory.Pill mode = new UiFactory.Pill("New laboratory", Theme.PRIMARY_TINT, Theme.NAVY);
    private final JTextField name = UiFactory.textField(80);
    private final JTextField address = UiFactory.textField(120);
    private final LookupComboBox city = new LookupComboBox("Select or type a city", true);
    private final JTextField contact = UiFactory.textField(12);
    private final JButton save = UiFactory.primaryButton("Add laboratory");
    private final Map<Long, Laboratory> shown = new HashMap<>();
    private long editingId = 0;

    public LaboratoriesPanel() {
        super("Laboratories", "Laboratories that offer tests. Deactivated labs disappear from patient searches.");
        table.onSelect(this::onLabSelected);
        form.addFull(mode);
        form.addField("name", "Laboratory name", true, name, "2 to 80 characters, unique in its city");
        form.addField("address", "Address", true, address, "e.g. Jinnah Avenue, Block 4");
        form.addField("city", "City", true, city, "Pick a city or type a new one");
        form.addField("contact", "Contact number", true, contact, "Format 03XX-XXXXXXX");
        save.addActionListener(event -> onSaveClicked());
        JButton fresh = UiFactory.secondaryButton("New laboratory");
        fresh.addActionListener(event -> startNew());
        JButton reactivate = UiFactory.secondaryButton("Reactivate");
        reactivate.addActionListener(event -> onStatusClicked(true));
        JButton deactivate = UiFactory.dangerButton("Deactivate");
        deactivate.addActionListener(event -> onStatusClicked(false));
        form.addFull(UiFactory.buttonRow(save, fresh));
        form.addFull(UiFactory.buttonRow(reactivate, deactivate));
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Laboratories", "Select a laboratory to edit it", table),
                UiFactory.card("Laboratory details", null, form) }, 3, 2);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadCities, cities -> {
            if (cities.isSuccess()) city.setItems(cities.getData());
            UiTask.run(this, controller::loadLaboratories, result -> {
                if (!result.isSuccess()) { showError(result.getMessage()); return; }
                shown.clear();
                List<Object[]> rows = new ArrayList<>();
                for (Laboratory l : result.getData()) {
                    shown.put(l.getId(), l);
                    rows.add(new Object[] { l.getId(), l.getName(), l.getAddressLine(), l.getCity(), l.getContactNumber(),
                            l.isActive() ? "Active" : "Inactive" });
                }
                table.setRows(rows, "No laboratories yet. Fill the form and click Add laboratory.");
            });
        });
    }

    private void onLabSelected() {
        Laboratory l = shown.get(table.selectedId());
        if (l == null) return;
        editingId = l.getId();
        mode.setText("Editing laboratory " + l.getId());
        name.setText(l.getName());
        address.setText(l.getAddressLine());
        city.selectByName(l.getCity());
        contact.setText(l.getContactNumber());
        save.setText("Save changes");
        form.clearErrors();
    }

    private void startNew() {
        editingId = 0;
        mode.setText("New laboratory");
        name.setText(""); address.setText(""); contact.setText("");
        city.setSelectedIndex(0);
        save.setText("Add laboratory");
        form.clearErrors();
    }

    private void onSaveClicked() {
        long id = editingId;
        String nameText = name.getText();
        String addressText = address.getText();
        String cityText = city.selectedText();
        String contactText = contact.getText();
        UiTask.run(this, () -> controller.saveLaboratory(id, nameText, addressText, cityText, contactText), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, id == 0 ? "Laboratory added" : "Laboratory updated");
            if (result.isSuccess()) { startNew(); onShow(); }
        });
    }

    private void onStatusClicked(boolean active) {
        long id = table.selectedId();
        if (!active && id > 0 && !Popup.confirm(this, "Deactivate this laboratory?",
                "Its tests will be hidden from patient searches until you reactivate it.", "Yes, deactivate", true)) return;
        UiTask.run(this, () -> controller.setLaboratoryActive(id, active), result -> {
            showOutcome(result, active ? "Laboratory reactivated" : "Laboratory deactivated");
            if (result.isSuccess()) onShow();
        });
    }
}
