package pulse.view.panels;

import pulse.controller.AppointmentController;
import pulse.model.entity.Domain.Appointment;
import pulse.model.entity.Domain.Role;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Patient appointment history or doctor's appointment schedule. */
public final class AppointmentsPanel extends PanelBase {
    private final AppointmentController controller = new AppointmentController();
    private final DefaultTableModel model = Ui.tableModel("ID", "Patient", "Doctor", "Date", "Time", "Type", "Status", "Payment", "Fee (Rs)");
    private final JTable table = Ui.table(model);
    private List<Appointment> appointments = new ArrayList<>();

    public AppointmentsPanel(pulse.model.entity.Domain.UserAccount user) {
        super(user, user.role() == Role.DOCTOR ? "Scheduled appointments" : "My appointments",
                user.role() == Role.DOCTOR ? "Review patient bookings and their current appointment status." : "Review or cancel your upcoming unpaid bookings.");
        JPanel card = Ui.card("Appointment records"); card.add(new JScrollPane(table), BorderLayout.CENTER);
        javax.swing.JButton refresh = Ui.secondary("Refresh"); refresh.addActionListener(event -> refresh());
        javax.swing.JButton cancel = Ui.primary("Cancel selected appointment"); cancel.addActionListener(event -> cancel());
        JPanel actions = Ui.actions(refresh); if (user.role() == Role.PATIENT) actions.add(cancel);
        card.add(actions, BorderLayout.SOUTH); setContent(card); refresh();
    }

    private void refresh() {
        load(() -> user.role() == Role.DOCTOR ? controller.doctorAppointments(user, false) : controller.patientAppointments(user), rows -> {
            appointments = rows; model.setRowCount(0);
            for (Appointment appointment : rows) model.addRow(new Object[]{appointment.id(), appointment.patientName(), appointment.doctorName(),
                    appointment.date(), appointment.start() + "–" + appointment.end(), appointment.type(), appointment.status(),
                    appointment.paymentStatus(), appointment.fee()});
            setStatus(rows.size() + " appointment(s).", false);
        }, "Loading appointments…");
    }

    private void cancel() {
        int row = table.getSelectedRow();
        if (row < 0) { form.error(new pulse.validation.ValidationException("appointment", "Select an appointment first.")); return; }
        int index = table.convertRowIndexToModel(row); Appointment appointment = appointments.get(index);
        if (!"CONFIRMED".equals(appointment.status())) { form.error(new pulse.validation.ValidationException("appointment", "Only confirmed appointments can be cancelled.")); return; }
        int choice = javax.swing.JOptionPane.showConfirmDialog(this, "Cancel appointment #" + appointment.id() + "?", "Confirm cancellation", javax.swing.JOptionPane.YES_NO_OPTION);
        if (choice != javax.swing.JOptionPane.YES_OPTION) return;
        load(() -> { controller.cancel(user, appointment.id()); return true; }, ignored -> { setStatus("Appointment cancelled and its slot released.", false); refresh(); }, "Cancelling appointment…");
    }
}
