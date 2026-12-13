package pulse.view.panels;

import pulse.controller.AppointmentController;
import pulse.controller.LabResultsController;
import pulse.model.entity.Domain.Appointment;
import pulse.model.entity.Domain.LabResult;
import pulse.model.entity.Domain.ResultFile;
import pulse.model.entity.Domain.Role;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/** Patient-owned lab reports or reports for a doctor's own patients. */
public final class LabResultsPanel extends PanelBase {
    private final LabResultsController controller=new LabResultsController();
    private final AppointmentController appointments=new AppointmentController();
    private final JComboBox<PatientChoice> patient=Ui.combo();
    private final DefaultTableModel model=Ui.tableModel("Result ID","Patient","Test","Laboratory","Report date","File");
    private final JTable table=Ui.table(model);
    private List<LabResult> results=new ArrayList<>();
    private Map<Long,PatientChoice> patients=new LinkedHashMap<>();

    public LabResultsPanel(pulse.model.entity.Domain.UserAccount user){
        super(user,"View lab test results",user.role()==Role.DOCTOR?"Select a patient you have treated to view their uploaded reports.":"Review and download reports uploaded for your account.");
        JPanel card=Ui.card("Uploaded reports");
        if(user.role()==Role.DOCTOR){JPanel filter=new JPanel(new BorderLayout(8,0));filter.setOpaque(false);filter.add(new javax.swing.JLabel("Patient"),BorderLayout.WEST);filter.add(patient,BorderLayout.CENTER);javax.swing.JButton change=Ui.secondary("Load reports");change.addActionListener(event->loadResults());filter.add(change,BorderLayout.EAST);card.add(filter,BorderLayout.NORTH);}
        card.add(new JScrollPane(table),BorderLayout.CENTER);
        javax.swing.JButton refresh=Ui.secondary("Refresh");refresh.addActionListener(event->refresh());
        javax.swing.JButton open=Ui.primary("Save selected report");open.addActionListener(event->openSelected());
        card.add(Ui.actions(refresh,open),BorderLayout.SOUTH);setContent(card);refresh();
    }

    private void refresh(){
        if(user.role()==Role.PATIENT){loadResults();return;}
        load(()->appointments.doctorAppointments(user,false),rows->{patients.clear();patient.removeAllItems();for(Appointment a:rows)patients.putIfAbsent(a.patientId(),new PatientChoice(a.patientId(),a.patientName()));for(PatientChoice choice:patients.values())patient.addItem(choice);if(patients.isEmpty()){model.setRowCount(0);setStatus("No patients are linked to your appointments yet.",false);}else loadResults();},"Loading your patient list…");
    }
    private void loadResults(){
        PatientChoice selected=(PatientChoice)patient.getSelectedItem();
        if(user.role()==Role.DOCTOR&&selected==null){model.setRowCount(0);return;}
        String patientId=user.role()==Role.DOCTOR?Long.toString(selected.id):"";
        load(()->controller.list(user,patientId),rows->{results=rows;model.setRowCount(0);for(LabResult result:rows)model.addRow(new Object[]{result.id(),result.patientName(),result.testName(),result.labName(),result.reportDate(),result.fileName()});setStatus(rows.size()+" report(s) available.",false);},"Loading lab reports…");
    }
    private void openSelected(){int row=table.getSelectedRow();if(row<0){form.error(new pulse.validation.ValidationException("result","Select a report first."));return;}LabResult result=results.get(table.convertRowIndexToModel(row));PatientChoice selected=(PatientChoice)patient.getSelectedItem();String patientId=user.role()==Role.DOCTOR&&selected!=null?Long.toString(selected.id):"";
        load(()->controller.open(user,patientId,Long.toString(result.id())),file->{try{saveFile(file);}catch(Exception exception){form.error(exception);}},"Checking report access…");}
    private void saveFile(ResultFile file)throws Exception{
        JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Save lab report");chooser.setSelectedFile(new java.io.File(file.result().fileName()));
        chooser.setFileFilter(new FileNameExtensionFilter(file.result().mimeType().contains("pdf")?"PDF report":"Image report",file.result().fileName().toLowerCase().endsWith(".pdf")?"pdf":"png","jpg","jpeg"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path target=chooser.getSelectedFile().toPath();if(Files.exists(target)){int choice=javax.swing.JOptionPane.showConfirmDialog(this,"Overwrite the existing file?","Confirm overwrite",javax.swing.JOptionPane.YES_NO_OPTION);if(choice!=javax.swing.JOptionPane.YES_OPTION)return;}
        Files.write(target,file.content());setStatus("Report saved to "+target.toAbsolutePath(),false);
    }
    private record PatientChoice(long id,String name){@Override public String toString(){return name+" · patient #"+id;}}
}
