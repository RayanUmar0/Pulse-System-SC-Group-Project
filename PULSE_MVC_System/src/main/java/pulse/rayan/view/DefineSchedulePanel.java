package pulse.rayan.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.DatePicker;
import pulse.common.view.FormGrid;
import pulse.common.view.TimePicker;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.rayan.controller.ScheduleController;
import pulse.rayan.model.ScheduleSlot;

/**
 * Rayan - Use case: Define / Update Schedule (Doctor).
 * Call path: Add window -> onAddClicked() -> ScheduleController.addWindow(...) -> ScheduleSlot.insertSlots(...)
 *            Update     -> onUpdateClicked() -> ScheduleController.updateSlot(...) -> ScheduleSlot.updateSlot(...)
 */
public class DefineSchedulePanel extends BasePanel {
    private final ScheduleController controller = new ScheduleController();
    private final DataTable table = new DataTable("Slot ID", "Date", "Start", "End", "Status");
    private final FormGrid form = new FormGrid(1);
    private final DatePicker date = new DatePicker(LocalDate.now().plusDays(1));
    private final TimePicker start = new TimePicker(LocalTime.of(9, 0),
            ScheduleController.OPENING_TIME, ScheduleController.LAST_START_TIME);
    private final TimePicker end = new TimePicker(LocalTime.of(11, 0),
            ScheduleController.EARLIEST_END_TIME, ScheduleController.CLOSING_TIME);
    private final JTextField duration = UiFactory.textField(3);
    private final JLabel preview = UiFactory.hint(" ");
    private final JRadioButton available = UiFactory.radio("Available for booking");
    private final JRadioButton unavailable = UiFactory.radio("Unavailable (blocked)");
    private final Map<Long, ScheduleSlot> shown = new HashMap<>();

    public DefineSchedulePanel() {
        super("Define / Update Schedule", "Add a time window and PULSE splits it into bookable slots.");
        table.onSelect(this::onSlotSelected);
        duration.setText("30");
        ButtonGroup statusGroup = new ButtonGroup();
        statusGroup.add(available);
        statusGroup.add(unavailable);
        available.setSelected(true);
        JPanel statusRow = UiFactory.optionRow(available, unavailable);

        form.addField("date", "Schedule date", true, date, "Today or later, within one year");
        form.addField("start", "Start time", true, start, "08:00–19:45, in 15-minute steps");
        form.addField("end", "End time", true, end, "After start; latest end is 20:00");
        form.addField("duration", "Slot duration (minutes)", true, duration, "Any whole number from 10 to 240");
        form.addFull(preview);
        form.addField("status", "Schedule status", true, statusRow, "Unavailable slots are hidden from patients");
        JButton add = UiFactory.primaryButton("Add window");
        add.addActionListener(event -> onAddClicked());
        JButton update = UiFactory.secondaryButton("Update selected slot");
        update.addActionListener(event -> onUpdateClicked());
        JButton delete = UiFactory.dangerButton("Delete selected slot");
        delete.addActionListener(event -> onDeleteClicked());
        form.addFull(UiFactory.buttonRow(add));
        form.addFull(UiFactory.buttonRow(update, delete));
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("My schedule", "Select a slot to update or delete it", table),
                UiFactory.card("Add or change time", null, form) }, 3, 2);
        // Live preview: how many slots the window gives, before the doctor clicks Add.
        start.addActionListener(event -> {
            updateEndTimeChoices();
            updatePreview();
        });
        end.addActionListener(event -> updatePreview());
        duration.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updatePreview(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updatePreview(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updatePreview(); }
        });
        updateEndTimeChoices();
        updatePreview();
    }

    /** Only offer an end time later than the selected start, up to the 20:00 closing time. */
    private void updateEndTimeChoices() {
        LocalTime from = start.getTime();
        if (from == null) return;
        LocalTime firstEnd = from.plusMinutes(15);
        if (firstEnd.isBefore(ScheduleController.EARLIEST_END_TIME)) firstEnd = ScheduleController.EARLIEST_END_TIME;
        if (!firstEnd.isAfter(ScheduleController.CLOSING_TIME)) {
            end.setTimeRange(firstEnd, ScheduleController.CLOSING_TIME);
        }
    }

    /** Shows "4 slots: 09:00, 09:30, ..." under the duration field while the doctor types. */
    private void updatePreview() {
        int minutes;
        try { minutes = Integer.parseInt(duration.getText().trim()); } catch (NumberFormatException e) { minutes = 0; }
        LocalTime from = start.getTime();
        LocalTime to = end.getTime();
        if (minutes < 10 || from == null || to == null) { preview.setText("Enter a duration to preview the slots."); return; }
        List<LocalTime[]> slots = ScheduleController.splitIntoSlots(from, to, minutes);
        if (slots.isEmpty()) { preview.setText("This window does not divide evenly into " + minutes + "-minute slots."); return; }
        StringBuilder times = new StringBuilder();
        for (int i = 0; i < slots.size() && i < 6; i++) times.append(i == 0 ? "" : ", ").append(slots.get(i)[0]);
        if (slots.size() > 6) times.append(", ...");
        preview.setText("Preview: " + slots.size() + " slot(s) - " + times);
    }

    @Override
    public void onShow() { reload(); }

    private void reload() {
        UiTask.run(this, controller::loadMySchedule, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            shown.clear();
            List<Object[]> rows = new ArrayList<>();
            for (ScheduleSlot s : result.getData()) {
                shown.put(s.getId(), s);
                rows.add(new Object[] { s.getId(), s.getDate(), s.getStart(), s.getEnd(), s.getStatus() });
            }
            table.setRows(rows, "You have no schedule yet. Choose a date, start and end time and click Add window.");
        });
    }

    /** Selecting an existing slot copies it into the form so it can be updated. */
    private void onSlotSelected() {
        ScheduleSlot s = shown.get(table.selectedId());
        if (s == null) return;
        date.setDate(s.getDate());
        start.setSelectedItem(s.getStart());
        end.setSelectedItem(s.getEnd());
        available.setSelected(!"UNAVAILABLE".equals(s.getStatus()));
        unavailable.setSelected("UNAVAILABLE".equals(s.getStatus()));
        if ("BOOKED".equals(s.getStatus())) showError("This slot is booked by a patient, so it cannot be edited or deleted.");
        else showSuccess("Slot " + s.getId() + " selected. Change it and click Update selected slot.");
    }

    private void onAddClicked() {
        LocalDate chosenDate = date.getDate();
        LocalTime from = start.getTime();
        LocalTime to = end.getTime();
        String minutes = duration.getText();
        boolean isAvailable = available.isSelected();
        int count;
        try { count = ScheduleController.splitIntoSlots(from, to, Integer.parseInt(minutes.trim())).size(); }
        catch (NumberFormatException e) { count = 0; }
        if (count > 0 && !Popup.confirm(this, "Add " + count + " slot(s)?", "On " + chosenDate + " from " + from + " to " + to
                + ", " + minutes.trim() + " minutes each.", "Yes, add them", false)) return;
        UiTask.run(this, () -> controller.addWindow(chosenDate, from, to, minutes, isAvailable), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Schedule saved");
            if (result.isSuccess()) reload();
        });
    }

    private void onUpdateClicked() {
        long id = table.selectedId();
        LocalDate chosenDate = date.getDate();
        LocalTime from = start.getTime();
        LocalTime to = end.getTime();
        boolean isAvailable = available.isSelected();
        UiTask.run(this, () -> controller.updateSlot(id, chosenDate, from, to, isAvailable), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Slot updated");
            if (result.isSuccess()) reload();
        });
    }

    private void onDeleteClicked() {
        long id = table.selectedId();
        if (id > 0 && !Popup.confirm(this, "Delete slot " + id + "?", "Patients will no longer see this time.",
                "Yes, delete it", true)) return;
        UiTask.run(this, () -> controller.deleteSlot(id), result -> {
            showOutcome(result, "Slot deleted");
            if (result.isSuccess()) reload();
        });
    }
}
