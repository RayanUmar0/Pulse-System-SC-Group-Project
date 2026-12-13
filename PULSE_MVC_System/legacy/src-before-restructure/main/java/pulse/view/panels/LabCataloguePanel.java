package pulse.view.panels;

import pulse.controller.LabCatalogueController;
import pulse.model.entity.Domain.LabTestEntry;
import pulse.model.entity.Domain.UserAccount;
import pulse.view.Ui;
import pulse.validation.ValidationException;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Administrator screen for adding, editing and disabling database-backed lab tests. */
public final class LabCataloguePanel extends PanelBase {
    private final LabCatalogueController controller = new LabCatalogueController();
    private final JTextField search = Ui.field(20);
    private final JTextField id = Ui.field(8);
    private final JTextField name = Ui.field(20);
    private final JTextField category = Ui.field(16);
    private final JTextField price = Ui.field(12);
    private final JTextArea preparation = Ui.area(2, 30);
    private final JComboBox<LabChoice> laboratory = Ui.combo();
    private final JComboBox<String> availability = Ui.combo("AVAILABLE", "UNAVAILABLE");
    private final DefaultTableModel model = Ui.tableModel("ID", "Test", "Category", "Laboratory", "Location", "Price (Rs)", "Availability");
    private final JTable table = Ui.table(model);
    private List<LabTestEntry> tests = new ArrayList<>();

    public LabCataloguePanel(UserAccount admin) {
        super(admin, "Lab test catalogue", "Add tests offered by a laboratory, update their details, or mark them unavailable for new bookings.");

        JPanel searchCard = Ui.card("Find a test");
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.setOpaque(false);
        searchRow.add(new javax.swing.JLabel("Test, category or laboratory"));
        searchRow.add(search);
        javax.swing.JButton find = Ui.primary("Search");
        find.addActionListener(event -> refresh());
        searchRow.add(find);
        javax.swing.JButton reload = Ui.secondary("Refresh catalogue");
        reload.addActionListener(event -> { loadLaboratories(); refresh(); });
        searchRow.add(reload);
        searchCard.add(searchRow, BorderLayout.CENTER);

        JPanel editor = Ui.card("Add or edit test");
        JPanel fields = Ui.grid();
        id.setEditable(false);
        Ui.row(fields, 0, "Test ID (selected record)", id);
        Ui.row(fields, 1, "Test name", name);
        Ui.row(fields, 2, "Category", category);
        Ui.row(fields, 3, "Laboratory", laboratory);
        Ui.row(fields, 4, "Price (Rs)", price);
        Ui.row(fields, 5, "Availability", availability);
        Ui.row(fields, 6, "Preparation instructions", new JScrollPane(preparation));
        editor.add(fields, BorderLayout.CENTER);
        javax.swing.JButton save = Ui.primary("Save test");
        save.addActionListener(event -> save());
        javax.swing.JButton clear = Ui.secondary("New test / Clear");
        clear.addActionListener(event -> clearForm());
        editor.add(Ui.actions(save, clear), BorderLayout.SOUTH);

        JPanel records = Ui.card("Tests stored in the database");
        records.add(new JScrollPane(table), BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) fillSelected();
        });

        JPanel editorAndRecords = new JPanel(new BorderLayout(0, 10));
        editorAndRecords.setOpaque(false);
        editorAndRecords.add(records, BorderLayout.CENTER);
        editorAndRecords.add(editor, BorderLayout.SOUTH);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(searchCard, BorderLayout.NORTH);
        body.add(editorAndRecords, BorderLayout.CENTER);

        form.bind("testId", id);
        form.bind("testName", name);
        form.bind("category", category);
        form.bind("laboratory", laboratory);
        form.bind("price", price);
        form.bind("availability", availability);
        form.bind("preparation", preparation);
        setContent(body);
        loadLaboratories();
        refresh();
    }

    private void loadLaboratories() {
        load(() -> controller.laboratories(user), rows -> {
            Object current = laboratory.getSelectedItem();
            laboratory.removeAllItems();
            for (String[] row : rows) laboratory.addItem(new LabChoice(row[0], row[1], row[2]));
            if (current instanceof LabChoice choice) {
                for (int i = 0; i < laboratory.getItemCount(); i++) {
                    if (laboratory.getItemAt(i).id.equals(choice.id)) laboratory.setSelectedIndex(i);
                }
            }
            laboratory.setEnabled(laboratory.getItemCount() > 0);
            if (rows.isEmpty()) setStatus("No active laboratories are in the database. Add or activate a laboratory before adding tests.", true);
        }, "Loading active laboratories…");
    }

    private void refresh() {
        load(() -> controller.search(user, search.getText()), rows -> {
            tests = rows;
            model.setRowCount(0);
            for (LabTestEntry test : rows) model.addRow(new Object[]{test.id(), test.testName(), test.category(),
                    test.labName(), test.city(), test.price(), test.available() ? "AVAILABLE" : "UNAVAILABLE"});
            setStatus(rows.size() + " test(s) loaded from the database. Select a row to edit it.", false);
        }, "Loading lab tests…");
    }

    private void fillSelected() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        LabTestEntry test = tests.get(table.convertRowIndexToModel(row));
        id.setText(Long.toString(test.id()));
        name.setText(test.testName());
        category.setText(test.category());
        price.setText(test.price().toPlainString());
        preparation.setText(test.preparation());
        availability.setSelectedItem(test.available() ? "AVAILABLE" : "UNAVAILABLE");
        for (int i = 0; i < laboratory.getItemCount(); i++) {
            if (laboratory.getItemAt(i).id.equals(Long.toString(test.labId()))) laboratory.setSelectedIndex(i);
        }
    }

    private void save() {
        LabChoice selected = (LabChoice) laboratory.getSelectedItem();
        if (selected == null) {
            form.error(new ValidationException("laboratory", "There is no active laboratory to assign this test to."));
            return;
        }
        boolean editing = !id.getText().isBlank();
        load(() -> controller.save(user, id.getText(), name.getText(), category.getText(), selected.id,
                        price.getText(), preparation.getText(), String.valueOf(availability.getSelectedItem())),
                savedId -> {
                    setStatus("Lab test #" + savedId + (editing ? " updated" : " added")
                            + " in the database. Patients can find it in Search for Lab Tests.", false);
                    clearForm();
                    refresh();
                }, "Validating and saving lab test…");
    }

    private void clearForm() {
        table.clearSelection();
        id.setText("");
        name.setText("");
        category.setText("");
        price.setText("");
        preparation.setText("");
        availability.setSelectedItem("AVAILABLE");
        if (laboratory.getItemCount() > 0) laboratory.setSelectedIndex(0);
        form.clear();
    }

    private record LabChoice(String id, String name, String city) {
        @Override public String toString() { return name + " · " + city; }
    }
}
