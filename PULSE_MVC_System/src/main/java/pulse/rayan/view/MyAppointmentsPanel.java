package pulse.rayan.view;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.Navigator;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.rayan.controller.AppointmentController;
import pulse.rayan.model.Appointment;

/**
 * Rayan - My Appointments (part of Make Appointment). Patient: own bookings, can cancel.
 * Doctor: appointments booked with them. Status lifecycle: CONFIRMED -> COMPLETED / CANCELLED.
 * Call path: Cancel -> onCancelClicked() -> AppointmentController.cancelAppointment(id) -> Appointment.cancel
 */
public class MyAppointmentsPanel extends BasePanel {
    private final AppointmentController controller = new AppointmentController();
    private final JButton book = UiFactory.primaryButton("Book new appointment");
    private final DataTable table = new DataTable("ID", "Date", "Time", "Doctor", "Patient", "Type", "Status", "Fee (Rs.)", "Paid");

    public MyAppointmentsPanel() {
        super("My Appointments", "All your appointments. Blue = confirmed or completed, red = cancelled.");
        JButton cancel = UiFactory.dangerButton("Cancel appointment");
        cancel.addActionListener(event -> onCancelClicked());
        JButton refresh = UiFactory.secondaryButton("Refresh");
        refresh.addActionListener(event -> onShow());
        book.addActionListener(event -> Navigator.open("book-appointment", 0));
        JPanel body = new JPanel(new java.awt.BorderLayout(0, pulse.common.theme.Theme.SPACE_M));
        body.add(table, java.awt.BorderLayout.CENTER);
        body.add(UiFactory.buttonRow(book, refresh, cancel), java.awt.BorderLayout.SOUTH);
        addCard("Appointments", "Select an appointment, then use a button below", body);
    }

    @Override
    public void onShow() {
        book.setVisible(SessionContext.hasRole(Role.PATIENT));
        UiTask.run(this, controller::loadMyAppointments, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            List<Object[]> rows = new ArrayList<>();
            for (Appointment a : result.getData()) {
                rows.add(new Object[] { a.getId(), a.getDate(), a.getStart() + "-" + a.getEnd(), "Dr. " + a.getDoctorName(),
                        a.getPatientName(), a.getType(), a.getStatus(), a.getFee().toPlainString(), a.isPaid() ? "Yes" : "No" });
            }
            table.setRows(rows, SessionContext.hasRole(Role.DOCTOR)
                    ? "No patient has booked you yet. Add free slots in Define Schedule so patients can book."
                    : "No appointments yet. Use Search Doctor or Book Appointment to book one.");
        });
    }

    private void onCancelClicked() {
        long id = table.selectedId();
        if (id > 0 && !Popup.confirm(this, "Cancel appointment " + id + "?",
                "The time slot will be released for other patients. A paid fee is marked as refunded.", "Yes, cancel it", true)) return;
        UiTask.run(this, () -> controller.cancelAppointment(id), result -> {
            showOutcome(result, "Appointment cancelled");
            if (result.isSuccess()) onShow();
        });
    }
}
