package pulse.rayan.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private final JButton payNow = UiFactory.primaryButton("Pay now");
    private final DataTable table = new DataTable("ID", "Date", "Time", "Doctor", "Patient", "Type", "Status", "Fee (Rs.)", "Paid");
    private final Map<Long, Appointment> shownAppointments = new HashMap<>();

    public MyAppointmentsPanel() {
        super("My Appointments", "All your appointments. Blue = confirmed or completed, red = cancelled.");
        JButton cancel = UiFactory.dangerButton("Cancel appointment");
        cancel.addActionListener(event -> onCancelClicked());
        JButton refresh = UiFactory.secondaryButton("Refresh");
        refresh.addActionListener(event -> onShow());
        book.addActionListener(event -> Navigator.open("book-appointment", 0));
        payNow.setEnabled(false);
        payNow.setToolTipText("Select an unpaid appointment to continue to payment.");
        payNow.addActionListener(event -> onPaySelected());
        table.onSelect(this::updatePaymentAction);
        JPanel body = new JPanel(new java.awt.BorderLayout(0, pulse.common.theme.Theme.SPACE_M));
        body.add(table, java.awt.BorderLayout.CENTER);
        body.add(UiFactory.buttonRow(book, refresh, payNow, cancel), java.awt.BorderLayout.SOUTH);
        addCard("Appointments", "Select an appointment, then use a button below", body);
    }

    @Override
    public void onShow() {
        boolean patient = SessionContext.hasRole(Role.PATIENT);
        book.setVisible(patient);
        payNow.setVisible(patient);
        payNow.setEnabled(false);
        shownAppointments.clear();
        UiTask.run(this, controller::loadMyAppointments, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            List<Object[]> rows = new ArrayList<>();
            for (Appointment a : result.getData()) {
                shownAppointments.put(a.getId(), a);
                rows.add(new Object[] { a.getId(), a.getDate(), a.getStart() + "-" + a.getEnd(), "Dr. " + a.getDoctorName(),
                        a.getPatientName(), a.getType(), a.getStatus(), a.getFee().toPlainString(), a.isPaid() ? "Yes" : "No" });
            }
            table.setRows(rows, SessionContext.hasRole(Role.DOCTOR)
                    ? "No patient has booked you yet. Add free slots in Define Schedule so patients can book."
                    : "No appointments yet. Use Search Doctor or Book Appointment to book one.");
            updatePaymentAction();
        });
    }

    /** Enables payment only for the patient's selected, unpaid, non-cancelled appointment. */
    private void updatePaymentAction() {
        Appointment selected = shownAppointments.get(table.selectedId());
        boolean payable = SessionContext.hasRole(Role.PATIENT) && selected != null
                && !selected.isPaid() && !"CANCELLED".equalsIgnoreCase(selected.getStatus());
        payNow.setEnabled(payable);
        if (payable) {
            payNow.setToolTipText("Continue to payment for appointment " + selected.getId() + ".");
        } else if (selected != null && selected.isPaid()) {
            payNow.setToolTipText("This appointment has already been paid.");
        } else {
            payNow.setToolTipText("Select an unpaid appointment to continue to payment.");
        }
    }

    private void onPaySelected() {
        Appointment selected = shownAppointments.get(table.selectedId());
        if (selected == null || selected.isPaid() || "CANCELLED".equalsIgnoreCase(selected.getStatus())) {
            updatePaymentAction();
            return;
        }
        Navigator.open("make-payment", selected.getId());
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
