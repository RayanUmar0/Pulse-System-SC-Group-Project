package pulse.view.panels;

import pulse.controller.AppointmentController;
import pulse.controller.DoctorSearchController;
import pulse.model.entity.Domain.Doctor;
import pulse.model.entity.Domain.ScheduleSlot;
import pulse.view.Theme;
import pulse.view.Ui;
import pulse.view.SpecialtyOptions;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Doctor search and appointment booking in one patient workflow. */
public final class DoctorSearchPanel extends PanelBase {
    private final DoctorSearchController searchController = new DoctorSearchController();
    private final AppointmentController appointmentController = new AppointmentController();
    private final JTextField name = Ui.field(16);
    private final JTextField symptoms = Ui.field(16);
    private final JTextField minimumFee = Ui.field(8);
    private final JTextField maximumFee = Ui.field(8);
    private final JComboBox<String> specialty = Ui.combo("Any specialty");
    private final JComboBox<String> city = Ui.combo("Any city");
    private final javax.swing.JCheckBox availableOnly = new javax.swing.JCheckBox("Only doctors with open slots", false);
    private final DefaultTableModel model = Ui.tableModel("ID", "Doctor", "Specialty", "Qualifications", "City", "Experience", "Fee (Rs)", "Availability");
    private final JTable table = Ui.table(model);
    private final JComboBox<SlotChoice> slots = Ui.combo();
    private final JComboBox<String> type = Ui.combo("ONLINE", "PHYSICAL");
    private final JTextArea reason = Ui.area(2, 24);
    private List<Doctor> doctors = new ArrayList<>();

    public DoctorSearchPanel(pulse.model.entity.Domain.UserAccount user) {
        super(user, "Find a doctor", "Browse active doctor profiles, then select an available time to book.");
        JPanel filters = Ui.card("Search filters");
        JPanel grid = Ui.grid();
        Ui.row(grid, 0, "Doctor name", name);
        Ui.row(grid, 1, "Specialty", specialty);
        Ui.row(grid, 2, "Location", city);
        Ui.row(grid, 3, "Symptoms", symptoms);
        JPanel fee = new JPanel(new GridLayout(1, 2, 8, 0)); fee.setOpaque(false); fee.add(minimumFee); fee.add(maximumFee);
        Ui.row(grid, 4, "Fee range (min / max)", fee);
        Ui.row(grid, 5, "Availability", availableOnly);
        filters.add(grid, BorderLayout.CENTER);
        javax.swing.JButton find = Ui.primary("Search doctors");
        find.addActionListener(event -> search());
        javax.swing.JButton clear=Ui.secondary("Clear filters");clear.addActionListener(event->clearFilters());
        filters.add(Ui.actions(find, clear), BorderLayout.SOUTH);

        JPanel booking = Ui.card("Selected doctor and appointment");
        JPanel bookingFields = Ui.grid();
        Ui.row(bookingFields, 0, "Available time", slots);
        Ui.row(bookingFields, 1, "Appointment type", type);
        Ui.row(bookingFields, 2, "Reason (optional)", new JScrollPane(reason));
        booking.add(bookingFields, BorderLayout.CENTER);
        javax.swing.JButton book = Ui.primary("Book selected slot");
        book.addActionListener(event -> book());
        booking.add(Ui.actions(book), BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 10)); body.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout(0, 10)); top.setOpaque(false); top.add(filters, BorderLayout.NORTH);
        top.add(Ui.titledContent("Matching doctors", new JScrollPane(table)), BorderLayout.CENTER);
        body.add(top, BorderLayout.CENTER); body.add(booking, BorderLayout.SOUTH);
        table.getSelectionModel().addListSelectionListener(event -> { if (!event.getValueIsAdjusting()) selectDoctor(); });
        setContent(body);
        bindFields();
        loadSuggestions();
        search();
    }

    private void bindFields() {
        form.bind("name", name); form.bind("specialty", specialty); form.bind("city", city);
        form.bind("symptoms", symptoms); form.bind("minFee", minimumFee); form.bind("maxFee", maximumFee);
        form.bind("schedule", slots); form.bind("type", type); form.bind("reason", reason);
    }

    private void loadSuggestions() {
        load(() -> List.of(searchController.specialties(), searchController.cities()), values -> {
            setChoices(specialty, SpecialtyOptions.merge(values.get(0)), "Any specialty");
            setChoices(city, values.get(1), "Any city");
        }, "Loading filter choices…");
    }

    private void search() {
        form.clear();
        load(() -> searchController.search(user, name.getText(), selected(specialty), selected(city), symptoms.getText(),
                        minimumFee.getText(), maximumFee.getText(), availableOnly.isSelected()), matches -> {
                    doctors = matches; model.setRowCount(0); slots.removeAllItems();
                    for (Doctor doctor : matches) model.addRow(new Object[]{doctor.userId(), doctor.name(), doctor.specialty(),
                            value(doctor.qualifications()),value(doctor.city()), doctor.experienceYears() == null ? "Not listed" : doctor.experienceYears() + " years",
                            doctor.fee(), doctor.available() ? "Slots available" : "No open slots"});
                    setStatus(matches.isEmpty() ? "No matching doctors. Adjust the filters or clear them to browse all." : matches.size() + " doctor(s) found. Select one to load its open times.", false);
                }, "Searching doctor profiles…");
    }

    private void selectDoctor() {
        int row = table.getSelectedRow(); if (row < 0) return;
        int index = table.convertRowIndexToModel(row); if (index < 0 || index >= doctors.size()) return;
        Doctor doctor = doctors.get(index); slots.removeAllItems();
        load(() -> appointmentController.availableSlots(user, doctor.userId()), found -> {
            for (ScheduleSlot slot : found) slots.addItem(new SlotChoice(slot));
            if (found.isEmpty()) setStatus("This doctor has no future appointment times available.", false);
            else setStatus("Choose an open time, then book it.", false);
        }, "Loading available times…");
    }

    private void book() {
        SlotChoice selected = (SlotChoice) slots.getSelectedItem();
        if (selected == null) { form.error(new pulse.validation.ValidationException("schedule", "Select a doctor with an available time.")); return; }
        load(() -> appointmentController.book(user, String.valueOf(selected.slot.id()), String.valueOf(type.getSelectedItem()), reason.getText()),
                id -> { setStatus("Appointment #" + id + " confirmed. Open My appointments to review it.", false); search(); }, "Saving appointment…");
    }

    private void clearFilters() {
        name.setText(""); symptoms.setText(""); minimumFee.setText(""); maximumFee.setText("");
        specialty.setSelectedIndex(0); city.setSelectedIndex(0); availableOnly.setSelected(false); search();
    }

    private String selected(JComboBox<String> box) {
        Object value = box.isEditable() ? box.getEditor().getItem() : box.getSelectedItem();
        String text = value == null ? "" : value.toString();
        return text.startsWith("Any ") ? "" : text;
    }

    private void setChoices(JComboBox<String> box, List<String> choices, String first) {
        Object old = box.isEditable() ? box.getEditor().getItem() : box.getSelectedItem();
        box.removeAllItems(); box.addItem(first); for (String choice : choices) box.addItem(choice); box.setEditable(true);
        if (old != null && !old.toString().isBlank()) box.getEditor().setItem(old);
        box.setFont(Theme.BODY);
    }

    private static String value(String value) { return value == null || value.isBlank() ? "Not listed" : value; }

    private record SlotChoice(ScheduleSlot slot) {
        @Override public String toString() { return "#" + slot.id() + " · " + slot.date() + " · " + slot.start() + "–" + slot.end(); }
    }
}
