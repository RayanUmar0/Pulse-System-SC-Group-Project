package pulse.common.lookup.view;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import pulse.common.lookup.controller.LookupAdminController;
import pulse.common.model.LookupList;
import pulse.common.result.Result;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;

/**
 * Admin: Dropdown Lists (common). Manage the values of the dynamic dropdowns.
 * Adding a value is a new database row: no Java change is needed for a new specialty, category or payment method.
 * Call path: onAddClicked() -> LookupAdminController.addValue(list, name) -> LookupItem.findOrCreate(...)
 */
public class LookupAdminPanel extends BasePanel {
    private final LookupAdminController controller = new LookupAdminController();
    private final JComboBox<LookupList> listChoice = new JComboBox<>(LookupList.values());
    private final JTextField nameField = UiFactory.textField(60);
    private final FormGrid form = new FormGrid(1);
    private final DataTable table = new DataTable("ID", "Name", "Status", "Used by records");

    public LookupAdminPanel() {
        super("Dropdown Lists", "Every choice list in PULSE lives in the database. Add, rename or switch values off here.");
        UiFactory.styleInput(listChoice);
        listChoice.addActionListener(event -> { nameField.setText(""); updateLimit(); reload(); });
        form.addField("list", "List", true, listChoice, "Which dropdown to manage");
        form.addField("name", "Name", true, nameField, " ");
        updateLimit();
        JButton add = UiFactory.primaryButton("Add value");
        add.addActionListener(event -> onAddClicked());
        JButton rename = UiFactory.secondaryButton("Rename selected");
        rename.addActionListener(event -> onRenameClicked());
        JButton reactivate = UiFactory.secondaryButton("Reactivate selected");
        reactivate.addActionListener(event -> onSetActiveClicked(true));
        JButton deactivate = UiFactory.dangerButton("Deactivate selected");
        deactivate.addActionListener(event -> onSetActiveClicked(false));
        form.addFull(UiFactory.buttonRow(add, rename));
        form.addFull(UiFactory.buttonRow(reactivate, deactivate));
        table.onSelect(() -> nameField.setText(table.selectedValue(1)));
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Values", "Inactive values stay on old records but are not offered again", table),
                UiFactory.card("Add or change a value", null, form) }, 3, 2);
    }

    /** Each list has its own longest name (the size of its database column). */
    private void updateLimit() {
        UiFactory.limit(nameField, selectedList().maxLength());
        form.showHint("name", "2 to " + selectedList().maxLength() + " characters: letters, spaces, & - /");
    }

    @Override
    public void onShow() { reload(); }

    private LookupList selectedList() { return (LookupList) listChoice.getSelectedItem(); }

    private void reload() {
        LookupList list = selectedList();
        UiTask.run(this, () -> controller.loadList(list), result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            List<Object[]> rows = new ArrayList<>(result.getData());
            table.setRows(rows, "No values yet. Type a name and click Add value.");
        });
    }

    private void onAddClicked() {
        LookupList list = selectedList();
        String name = nameField.getText();
        UiTask.run(this, () -> controller.addValue(list, name), this::afterChange);
    }

    private void onRenameClicked() {
        LookupList list = selectedList();
        long id = table.selectedId();
        String name = nameField.getText();
        UiTask.run(this, () -> controller.rename(list, id, name), this::afterChange);
    }

    private void onSetActiveClicked(boolean active) {
        long id = table.selectedId();
        if (!active && id > 0 && !Popup.confirm(this, "Deactivate \"" + table.selectedValue(1) + "\"?",
                "It will no longer be offered in dropdowns. Old records keep it.", "Yes, deactivate", true)) return;
        LookupList list = selectedList();
        UiTask.run(this, () -> controller.setActive(list, id, active), this::afterChange);
    }

    private void afterChange(Result<?> result) {
        form.showErrors(result.getFieldErrors());
        showOutcome(result, "Dropdown list updated");
        if (result.isSuccess()) { nameField.setText(""); reload(); }
    }
}
