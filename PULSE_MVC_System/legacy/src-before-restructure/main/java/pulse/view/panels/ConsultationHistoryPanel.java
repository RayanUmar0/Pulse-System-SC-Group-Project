package pulse.view.panels;

import pulse.controller.ConsultationController;
import pulse.model.entity.Domain.Consultation;
import pulse.model.entity.Domain.Role;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Read-only diagnosis history for the signed-in patient or doctor. */
public final class ConsultationHistoryPanel extends PanelBase {
    private final ConsultationController controller=new ConsultationController();
    private final DefaultTableModel model=Ui.tableModel("Consultation","Appointment","Patient","Doctor","Date","Attendance","Symptoms","Diagnosis","Advice","Disease","Prescription","Status");
    private final JTable table=Ui.table(model);
    public ConsultationHistoryPanel(pulse.model.entity.Domain.UserAccount user){super(user,"Consultation history","Review diagnosis notes saved for your own appointments.");JPanel card=Ui.card("Saved consultations");card.add(new JScrollPane(table),BorderLayout.CENTER);javax.swing.JButton refresh=Ui.secondary("Refresh");refresh.addActionListener(event->refresh());card.add(Ui.actions(refresh),BorderLayout.SOUTH);setContent(card);refresh();}
    private void refresh(){load(()->controller.history(user),rows->{model.setRowCount(0);for(Consultation c:rows)model.addRow(new Object[]{c.id(),c.appointmentId(),c.patientName(),c.doctorName(),c.appointmentDate(),c.attendance(),c.symptoms(),c.diagnosis(),c.advice(),c.diseaseNames(),c.prescription(),c.status()});setStatus(rows.size()+" consultation record(s).",false);},"Loading consultation history…");}
}
