package pulse.rayan.view;

import java.util.ArrayList;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.Navigator;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.rayan.controller.AppointmentController;
import pulse.rayan.model.ScheduleSlot;

/**
 * Rayan - Use case: Make Appointment (Patient).
 * Call path: choose specialty -> doctor -> loadFreeSlots(doctorId) ; Confirm -> onConfirmClicked()
 *            -> AppointmentController.bookSlot(...) -> Appointment.book(...) (one transaction)
 * Search Doctor (Huzaifa) opens this screen with receive(doctorId).
 */
public class BookAppointmentPanel extends BasePanel {
    private final AppointmentController controller = new AppointmentController();
    private final FormGrid chooser = new FormGrid(2);
    private final LookupComboBox specialty = new LookupComboBox("Any specialty", false);
    private final LookupComboBox doctor = new LookupComboBox("Select a doctor", false);
    private final DataTable slots = new DataTable("Slot ID", "Date", "Start", "End");
    private final FormGrid confirmForm = new FormGrid(1);
    private final JRadioButton online = UiFactory.radio("Online");
    private final JRadioButton physical = UiFactory.radio("Physical (clinic visit)");
    private final JTextArea symptoms = UiFactory.textArea(3, 200);
    private final JButton payNow = UiFactory.secondaryButton("Pay now");
    private long pendingDoctorId = 0;
    private long bookedAppointmentId = 0;
    private boolean loadingDoctors = false;

    public BookAppointmentPanel() {
        super("Book Appointment", "Choose a doctor, pick one of the doctor's free slots and confirm.");
        chooser.addField("specialty", "Specialty", false, specialty, "Filter the doctor list");
        chooser.addField("doctor", "Doctor", true, doctor, "Doctors with a complete profile");
        specialty.addActionListener(event -> { if (!loadingDoctors) loadDoctors(); });
        doctor.addActionListener(event -> { if (!loadingDoctors) loadSlots(true); });
        addCard("Step 1 - Choose a doctor", "Pick a specialty to shorten the list", chooser);

        slots.showMessage("Select a doctor to see the available dates and times.");

        ButtonGroup typeGroup = new ButtonGroup();
        typeGroup.add(online);
        typeGroup.add(physical);
        online.setSelected(true);
        JPanel typeRow = UiFactory.optionRow(online, physical);
        confirmForm.addField("type", "Appointment type", true, typeRow, "Online: the doctor records it in Online Diagnosis");
        confirmForm.addField("symptoms", "Symptoms / reason", false, symptoms, "Optional, helps the doctor prepare");
        JButton confirm = UiFactory.primaryButton("Confirm appointment");
        confirm.addActionListener(event -> onConfirmClicked());
        payNow.setVisible(false);
        payNow.addActionListener(event -> {
            if (bookedAppointmentId > 0) {
                long appointmentId = bookedAppointmentId;
                bookedAppointmentId = 0;
                payNow.setVisible(false);
                Navigator.open("make-payment", appointmentId);
            }
        });
        confirmForm.addFull(UiFactory.buttonRow(confirm, payNow));
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Step 2 - Choose a free slot", "Select one row", slots),
                UiFactory.card("Step 3 - Confirm", null, confirmForm) }, 3, 2);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadSpecialties, result -> {
            loadingDoctors = true;
            if (result.isSuccess()) specialty.setItems(result.getData());
            loadingDoctors = false;
            loadDoctors();
        });
    }

    /** Called by Search Doctor: pre-selects that doctor. */
    @Override
    public void receive(long doctorId) {
        pendingDoctorId = doctorId;
        loadingDoctors = true;
        specialty.setSelectedIndex(0);
        loadingDoctors = false;
        loadDoctors();
    }

    private void loadDoctors() {
        long specialtyId = specialty.selectedId();
        UiTask.run(this, () -> controller.loadDoctors(specialtyId), result -> {
            loadingDoctors = true;
            if (result.isSuccess()) doctor.setItems(result.getData());
            if (pendingDoctorId > 0) { doctor.selectById(pendingDoctorId); pendingDoctorId = 0; }
            loadingDoctors = false;
            if (result.isSuccess() && result.getData().isEmpty()) {
                slots.showMessage("No doctor has completed a profile for this specialty yet. Choose Any specialty.");
            }
            loadSlots(true);
        });
    }

    /** Step 6: the doctor's free dates and times. */
    private void loadSlots(boolean announce) {
        long doctorId = doctor.selectedId();
        long specialtyId = specialty.selectedId();
        if (doctorId == 0) { slots.showMessage("Select a doctor to see the available dates and times."); return; }
        UiTask.run(this, () -> controller.loadFreeSlots(doctorId, specialtyId), result -> {
            if (announce) showResult(result);
            if (!result.isSuccess()) { slots.showMessage(result.getMessage()); return; }
            List<Object[]> rows = new ArrayList<>();
            for (ScheduleSlot s : result.getData()) rows.add(new Object[] { s.getId(), s.getDate(), s.getStart(), s.getEnd() });
            slots.setRows(rows, result.getMessage());
            if (announce && result.getData().isEmpty()) showError(result.getMessage());
        });
    }

    private void onConfirmClicked() {
        long slotId = slots.selectedId();
        String type = online.isSelected() ? "ONLINE" : "PHYSICAL";
        String symptomsText = symptoms.getText();
        if (slotId > 0 && !Popup.confirm(this, "Book this appointment?", doctor.selectedText() + " on " + slots.selectedValue(1)
                + " at " + slots.selectedValue(2) + " (" + type.toLowerCase() + ").", "Yes, book it", false)) return;
        UiTask.run(this, () -> controller.bookSlot(slotId, type, symptomsText), result -> {
            confirmForm.showErrors(result.getFieldErrors());
            String slotError = result.getFieldErrors().get("slot");
            if (slotError == null) showOutcome(result, "Appointment booked");
            else {
                showError(slotError);
                Popup.error(this, "Select a free time slot", slotError);
            }
            if (result.isSuccess()) {
                bookedAppointmentId = result.getData();
                payNow.setVisible(true);
                symptoms.setText("");
            }
            loadSlots(false);   // alternate 1: refresh so the remaining free slots are shown
        });
    }
}
