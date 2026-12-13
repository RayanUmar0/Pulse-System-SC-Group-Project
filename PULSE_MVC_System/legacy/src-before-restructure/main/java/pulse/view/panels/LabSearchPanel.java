package pulse.view.panels;

import pulse.controller.LabController;
import pulse.model.entity.Domain.LabOffering;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/** Live lab-test search. Choosing a result copies its attributes back into the filters. */
public final class LabSearchPanel extends PanelBase {
    private final LabController controller = new LabController();
    private final JComboBox<String> testName = editable("Choose a test from the database or type a name");
    private final JComboBox<String> category = editable("Choose a category or type one");
    private final JComboBox<String> laboratory = editable("Choose a laboratory or type a name");
    private final JComboBox<String> location = editable("Choose a location or type a city");
    private final JTextField date = Ui.field(10);
    private final JTextField time = Ui.field(6);
    private final DefaultTableModel model = Ui.tableModel("ID", "Test", "Category", "Laboratory", "Location", "Price (Rs)", "Availability", "Past result");
    private final JTable table = Ui.table(model);
    private final javax.swing.JLabel details = new javax.swing.JLabel("Select a test to see its preparation instructions.");
    private final Timer debounce;
    private List<LabOffering> matches = new ArrayList<>();
    private boolean updatingFilters;
    private final Consumer<String> navigate;

    public LabSearchPanel(pulse.model.entity.Domain.UserAccount user, Consumer<String> navigate) {
        super(user, "Search for lab tests", "Choose a database suggestion or type a filter. Leave filters blank to browse all tests.");
        this.navigate=navigate;
        date.setText(LocalDate.now().plusDays(1).toString()); time.setText("09:00");
        date.setToolTipText("Use YYYY-MM-DD; choose a future date."); time.setToolTipText("Use 24-hour HH:MM time.");
        form.bind("testName", testName); form.bind("category", category); form.bind("laboratory", laboratory);
        form.bind("location", location); form.bind("date", date); form.bind("time", time);

        JPanel filters = Ui.card("Search filters");
        JPanel grid = Ui.grid();
        Ui.row(grid, 0, "Test name", testName); Ui.row(grid, 1, "Category", category);
        Ui.row(grid, 2, "Laboratory", laboratory); Ui.row(grid, 3, "Location", location);
        filters.add(grid, BorderLayout.CENTER);
        javax.swing.JButton search = Ui.primary("Search"); search.addActionListener(event -> searchNow());
        javax.swing.JButton clear = Ui.secondary("Clear filters"); clear.addActionListener(event -> clearFilters());
        filters.add(Ui.actions(search, clear), BorderLayout.SOUTH);

        JPanel booking = Ui.card("Selected test");
        JPanel bookingFields = Ui.grid();
        Ui.row(bookingFields, 0, "Preparation", details);
        JPanel dateTime = new JPanel(new GridLayout(1, 2, 8, 0)); dateTime.setOpaque(false); dateTime.add(date); dateTime.add(time);
        Ui.row(bookingFields, 1, "Booking date / time", dateTime);
        booking.add(bookingFields, BorderLayout.CENTER);
        javax.swing.JButton book = Ui.primary("Book selected test"); book.addActionListener(event -> book());
        javax.swing.JButton past=Ui.secondary("View past records");past.addActionListener(event->viewPastRecords());
        booking.add(Ui.actions(book,past), BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 10)); center.setOpaque(false);
        center.add(filters, BorderLayout.NORTH); center.add(Ui.titledContent("Matching lab tests", new JScrollPane(table)), BorderLayout.CENTER);
        JPanel body = new JPanel(new BorderLayout(0, 10)); body.setOpaque(false); body.add(center, BorderLayout.CENTER); body.add(booking, BorderLayout.SOUTH);
        table.getSelectionModel().addListSelectionListener(event -> { if (!event.getValueIsAdjusting()) selectTest(); });
        debounce = new Timer(300, event -> searchNow()); debounce.setRepeats(false);
        attachLiveSearch(testName); attachLiveSearch(category); attachLiveSearch(laboratory); attachLiveSearch(location);
        setContent(body);
        loadFilters();
        searchNow();
    }

    private void loadFilters() {
        load(() -> List.of(controller.values("test_name"), controller.values("category"),
                        controller.values("lab_name"), controller.values("city")), values -> {
            fill(testName, values.get(0)); fill(category, values.get(1)); fill(laboratory, values.get(2)); fill(location, values.get(3));
            searchNow();
        }, "Loading available tests…");
    }

    private void searchNow() {
        if (updatingFilters) return;
        form.clear();
        loadLatest("lab-search", () -> controller.search(user, value(testName), value(category), value(laboratory), value(location)), found -> {
            matches = found; model.setRowCount(0);
            for (LabOffering test : found) model.addRow(new Object[]{test.id(), test.testName(), test.category(), test.labName(),
                    test.city(), test.price(), test.available() ? "Available" : "Unavailable",test.hasPastResult()?"Yes":"No"});
            details.setText(found.isEmpty() ? "No matching lab tests. Clear or adjust filters to browse available tests." : "Select a row for preparation details and booking options.");
            setStatus(found.isEmpty() ? "No test matches the current filters." : found.size() + " matching test(s). Select one to fill its filter values.", false);
        }, "Searching lab catalogue…");
    }

    private void selectTest() {
        int row = table.getSelectedRow(); if (row < 0) return;
        int index = table.convertRowIndexToModel(row); if (index < 0 || index >= matches.size()) return;
        LabOffering selected = matches.get(index);
        updatingFilters = true;
        setValue(testName, selected.testName()); setValue(category, selected.category());
        setValue(laboratory, selected.labName()); setValue(location, selected.city());
        updatingFilters = false;
        details.setText("Preparation: " + (selected.preparation() == null || selected.preparation().isBlank() ? "No instructions listed." : selected.preparation())+" · Past result: "+(selected.hasPastResult()?"available":"none"));
        if (!selected.available()) setStatus("This test is currently unavailable for booking.", true);
        else setStatus("Test details selected. Choose a future date/time and book.", false);
    }

    private void book() {
        int row = table.getSelectedRow();
        if (row < 0) { form.error(new pulse.validation.ValidationException("test", "Select a test from the matching results.")); return; }
        int index = table.convertRowIndexToModel(row); LabOffering selected = matches.get(index);
        load(() -> controller.book(user, Long.toString(selected.id()), date.getText(), time.getText()), id -> {
            setStatus("Lab test appointment #" + id + " booked. You can pay for it from Payments.", false);
            searchNow();
        }, "Saving lab test booking…");
    }

    private void viewPastRecords(){int row=table.getSelectedRow();if(row<0){form.error(new pulse.validation.ValidationException("test","Select a test first."));return;}LabOffering selected=matches.get(table.convertRowIndexToModel(row));if(!selected.hasPastResult()){setStatus("No past report is saved for this test yet.",false);return;}navigate.accept("lab-results");}

    private void clearFilters() {
        updatingFilters = true; setValue(testName, ""); setValue(category, ""); setValue(laboratory, ""); setValue(location, ""); updatingFilters = false;
        searchNow();
    }

    private void attachLiveSearch(JComboBox<String> box) {
        JTextField editor = (JTextField) box.getEditor().getEditorComponent();
        editor.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() { if (!updatingFilters) debounce.restart(); }
            @Override public void insertUpdate(DocumentEvent event) { changed(); }
            @Override public void removeUpdate(DocumentEvent event) { changed(); }
            @Override public void changedUpdate(DocumentEvent event) { changed(); }
        });
        box.addActionListener(event -> { if (!updatingFilters) debounce.restart(); });
    }

    private static JComboBox<String> editable(String tooltip) {
        JComboBox<String> box = Ui.combo(); box.setEditable(true); box.setToolTipText(tooltip); return box;
    }
    private static String value(JComboBox<String> box) {
        Object item = box.getEditor().getItem(); return item == null ? "" : item.toString().trim();
    }
    private void fill(JComboBox<String> box, List<String> values) {
        Object current = box.getEditor().getItem(); box.removeAllItems();
        for (String value : values) box.addItem(value);
        box.setEditable(true); box.getEditor().setItem(current);
    }
    private static void setValue(JComboBox<String> box, String value) { box.getEditor().setItem(value); }
}
