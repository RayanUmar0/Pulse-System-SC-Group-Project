package pulse.view.panels;

import pulse.controller.ScheduleController;
import pulse.model.entity.Domain.ScheduleSlot;
import pulse.view.Theme;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Doctor schedule creation with a calendar date picker and fixed time choices. */
public final class SchedulePanel extends PanelBase {
    private final ScheduleController controller = new ScheduleController();
    private static final DateTimeFormatter TIME_LABEL = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private LocalDate selectedDate = LocalDate.now().plusDays(1);
    private final JButton datePicker = Ui.secondary("");
    private final JComboBox<String> start = timeBox("09:00 AM");
    private final JComboBox<String> end = timeBox("09:30 AM");
    private final JComboBox<String> duration = Ui.combo("30 min", "15 min", "45 min", "60 min");
    private final JComboBox<String> statusChoice = Ui.combo("AVAILABLE", "UNAVAILABLE");
    private final JLabel selectionInfo = new JLabel("Select a row to edit an unbooked slot.");
    private final DefaultTableModel model = Ui.tableModel("ID", "Date", "Start", "End", "Status");
    private final JTable table = Ui.table(model);
    private List<ScheduleSlot> schedule = new ArrayList<>();

    public SchedulePanel(pulse.model.entity.Domain.UserAccount user) {
        super(user, "Manage schedule", "Choose a future date and availability window. The system divides it into separate bookable appointments.");
        updateDateLabel();
        datePicker.setToolTipText("Open calendar and choose a future date");
        datePicker.addActionListener(event -> chooseDate());
        form.bind("schedule", table);
        form.bind("date", datePicker);
        form.bind("startTime", start);
        form.bind("endTime", end);
        form.bind("duration", duration);

        JPanel editor = Ui.card("Doctor availability window");
        JPanel fields = Ui.grid();
        JPanel times = new JPanel(new GridLayout(1, 2, 8, 0));
        times.setOpaque(false);
        times.add(start);
        times.add(end);
        Ui.row(fields, 0, "Appointment date", datePicker);
        Ui.row(fields, 1, "Available from / until", times);
        Ui.row(fields, 2, "Each appointment", duration);
        Ui.row(fields, 3, "Availability", statusChoice);
        Ui.row(fields, 4, "Selected slot", selectionInfo);
        editor.add(fields, BorderLayout.CENTER);

        JButton add = Ui.primary("Create appointment slots");
        add.addActionListener(event -> add());
        JButton update = Ui.secondary("Update selected slot");
        update.addActionListener(event -> update());
        JButton split = Ui.secondary("Split selected window");
        split.addActionListener(event -> splitSelected());
        editor.add(Ui.actions(add, split, update), BorderLayout.SOUTH);

        JPanel records = Ui.card("Your schedule");
        records.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton refresh = Ui.secondary("Refresh");
        refresh.addActionListener(event -> refresh());
        records.add(Ui.actions(refresh), BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(editor, BorderLayout.NORTH);
        content.add(records, BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) fillFromSelection();
        });
        setContent(content);
        refresh();
    }

    private static JComboBox<String> timeBox(String initial) {
        JComboBox<String> box = Ui.combo(timeOptions());
        box.setSelectedItem(initial);
        Dimension size = new Dimension(132, Theme.INPUT_HEIGHT);
        box.setPreferredSize(size);
        box.setMaximumSize(size);
        box.setToolTipText("Choose a time in 15-minute intervals");
        return box;
    }

    private static String[] timeOptions() {
        List<String> options = new ArrayList<>();
        for (int minutes = 0; minutes < 24 * 60; minutes += 15) {
            options.add(LocalTime.of(minutes / 60, minutes % 60).format(TIME_LABEL));
        }
        return options.toArray(String[]::new);
    }

    private void chooseDate() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Choose appointment date", Dialog.ModalityType.APPLICATION_MODAL);
        YearMonth[] month = {YearMonth.from(selectedDate)};
        JLabel monthLabel = new JLabel("", JLabel.CENTER);
        JPanel dayGrid = new JPanel(new GridLayout(0, 7, 4, 4));
        dayGrid.setOpaque(false);
        JPanel weekdays = new JPanel(new GridLayout(1, 7, 4, 4));
        weekdays.setOpaque(false);
        for (String day : new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
            JLabel label = new JLabel(day, JLabel.CENTER);
            label.setForeground(Theme.MUTED);
            weekdays.add(label);
        }

        Runnable[] renderCalendar = new Runnable[1];
        renderCalendar[0] = () -> {
            monthLabel.setText(month[0].format(DateTimeFormatter.ofPattern("MMMM yyyy")));
            dayGrid.removeAll();
            int sundayBasedOffset = month[0].atDay(1).getDayOfWeek().getValue() % 7;
            for (int i = 0; i < sundayBasedOffset; i++) dayGrid.add(new JLabel(""));
            for (int day = 1; day <= month[0].lengthOfMonth(); day++) {
                LocalDate date = month[0].atDay(day);
                JButton choice = new JButton(Integer.toString(day));
                choice.setFont(Theme.BODY);
                choice.setFocusPainted(false);
                choice.setEnabled(date.isAfter(LocalDate.now()));
                if (date.equals(selectedDate)) {
                    choice.setBackground(Theme.BLUE_LIGHT);
                    choice.setForeground(Theme.NAVY);
                    choice.setOpaque(true);
                }
                choice.addActionListener(event -> {
                    selectedDate = date;
                    updateDateLabel();
                    dialog.dispose();
                });
                dayGrid.add(choice);
            }
            dayGrid.revalidate();
            dayGrid.repaint();
        };

        JButton previous = Ui.secondary("‹");
        JButton next = Ui.secondary("›");
        previous.addActionListener(event -> { month[0] = month[0].minusMonths(1); renderCalendar[0].run(); });
        next.addActionListener(event -> { month[0] = month[0].plusMonths(1); renderCalendar[0].run(); });
        JPanel monthBar = new JPanel(new BorderLayout(8, 0));
        monthBar.setOpaque(false);
        monthBar.add(previous, BorderLayout.WEST);
        monthBar.add(monthLabel, BorderLayout.CENTER);
        monthBar.add(next, BorderLayout.EAST);

        JPanel calendar = new JPanel(new BorderLayout(0, 6));
        calendar.setOpaque(false);
        calendar.add(weekdays, BorderLayout.NORTH);
        calendar.add(dayGrid, BorderLayout.CENTER);
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 8, 12));
        body.add(monthBar, BorderLayout.NORTH);
        body.add(calendar, BorderLayout.CENTER);
        JButton close = Ui.secondary("Cancel");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(close);
        close.addActionListener(event -> dialog.dispose());

        renderCalendar[0].run();
        dialog.setLayout(new BorderLayout());
        dialog.add(body, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.setSize(340, 330);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void updateDateLabel() {
        datePicker.setText("Select date: " + selectedDate);
    }

    private void refresh() {
        load(() -> controller.list(user), rows -> {
            schedule = rows;
            model.setRowCount(0);
            for (ScheduleSlot slot : rows) model.addRow(new Object[]{slot.id(), slot.date(), slot.start(), slot.end(), slot.status()});
            setStatus(rows.size() + " future slot(s).", false);
        }, "Loading schedule…");
    }

    private void add() {
        load(() -> controller.add(user, selectedDate.toString(), databaseTime(start), databaseTime(end), Integer.toString(selectedDuration())), count -> {
            setStatus(count + " separate appointment slot(s) created. Each slot can be booked by one patient.", false);
            refresh();
        }, "Creating appointment slots…");
    }

    private void splitSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            form.error(new pulse.validation.ValidationException("schedule", "Select an available schedule window to split."));
            return;
        }
        ScheduleSlot slot = schedule.get(table.convertRowIndexToModel(row));
        if (!"AVAILABLE".equals(slot.status())) {
            form.error(new pulse.validation.ValidationException("schedule", "Only an available, unbooked window can be split."));
            return;
        }
        int choice = javax.swing.JOptionPane.showConfirmDialog(this,
                "Split this available window into " + selectedDuration() + " minute appointment slots?",
                "Split schedule window", javax.swing.JOptionPane.YES_NO_OPTION);
        if (choice != javax.swing.JOptionPane.YES_OPTION) return;
        load(() -> controller.split(user, Long.toString(slot.id()), selectedDate.toString(),
                databaseTime(start), databaseTime(end), Integer.toString(selectedDuration())), count -> {
            setStatus("Selected window split into " + count + " separate bookable slot(s).", false);
            refresh();
        }, "Splitting schedule window…");
    }

    private void update() {
        int row = table.getSelectedRow();
        if (row < 0) {
            form.error(new pulse.validation.ValidationException("schedule", "Select an unbooked slot first."));
            return;
        }
        ScheduleSlot slot = schedule.get(table.convertRowIndexToModel(row));
        if ("BOOKED".equals(slot.status())) {
            form.error(new pulse.validation.ValidationException("schedule", "Booked slots cannot be moved or closed. Add a separate time slot instead."));
            return;
        }
        load(() -> {
            controller.update(user, Long.toString(slot.id()), selectedDate.toString(), databaseTime(start),
                    databaseTime(end), String.valueOf(statusChoice.getSelectedItem()));
            return true;
        }, ok -> { setStatus("Schedule slot updated.", false); refresh(); }, "Updating schedule…");
    }

    private static String selectedTime(JComboBox<String> box) {
        Object value = box.getSelectedItem();
        return value == null ? "" : value.toString();
    }

    private static String databaseTime(JComboBox<String> box) {
        String value = selectedTime(box);
        try { return LocalTime.parse(value, TIME_LABEL).toString(); }
        catch (java.time.format.DateTimeParseException exception) { return ""; }
    }

    private int selectedDuration() {
        String value = String.valueOf(duration.getSelectedItem());
        return Integer.parseInt(value.substring(0, value.indexOf(' ')));
    }

    private void fillFromSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            selectionInfo.setText("Select a row to edit an unbooked slot.");
            return;
        }
        ScheduleSlot slot = schedule.get(table.convertRowIndexToModel(row));
        selectedDate = slot.date();
        updateDateLabel();
        start.setSelectedItem(slot.start().format(TIME_LABEL));
        end.setSelectedItem(slot.end().format(TIME_LABEL));
        duration.setSelectedItem("30 min");
        statusChoice.setSelectedItem("BOOKED".equals(slot.status()) ? "AVAILABLE" : slot.status());
        selectionInfo.setText("BOOKED".equals(slot.status())
                ? "Booked slot: editing is disabled; add a separate time slot instead."
                : "Slot #" + slot.id() + " is " + slot.status() + ".");
    }
}
