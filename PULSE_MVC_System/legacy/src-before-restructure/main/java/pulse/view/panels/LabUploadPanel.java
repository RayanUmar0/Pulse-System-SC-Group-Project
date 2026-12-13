package pulse.view.panels;

import pulse.controller.LabController;
import pulse.model.entity.Domain.LabRecord;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JFileChooser;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Technician upload queue. Only reports for tests assigned to the technician's lab are shown. */
public final class LabUploadPanel extends PanelBase {
    private final LabController controller=new LabController();
    private final JTextField reportDate=Ui.field(12);
    private final javax.swing.JLabel selectedFile=new javax.swing.JLabel("No report selected");
    private final DefaultTableModel model=Ui.tableModel("Record ID","Patient","Test","Laboratory","Appointment","Uploaded");
    private final JTable table=Ui.table(model);
    private List<LabRecord> queue=new ArrayList<>();
    private java.nio.file.Path file;

    public LabUploadPanel(pulse.model.entity.Domain.UserAccount user){
        super(user,"Upload lab test results","Select an assigned completed test and upload a valid PDF, JPG or PNG report (maximum 10 MB).");
        reportDate.setText(LocalDate.now().toString());form.bind("record",table);form.bind("reportDate",reportDate);form.bind("file",selectedFile);
        JPanel queueCard=Ui.card("Tests awaiting a report");queueCard.add(new JScrollPane(table),BorderLayout.CENTER);
        javax.swing.JButton refresh=Ui.secondary("Refresh queue");refresh.addActionListener(event->refresh());queueCard.add(Ui.actions(refresh),BorderLayout.SOUTH);
        JPanel upload=Ui.card("Report file");JPanel fields=Ui.grid();Ui.row(fields,0,"Report date (YYYY-MM-DD)",reportDate);Ui.row(fields,1,"Selected file",selectedFile);upload.add(fields,BorderLayout.CENTER);
        javax.swing.JButton choose=Ui.secondary("Choose report file");choose.addActionListener(event->chooseFile());
        javax.swing.JButton submit=Ui.primary("Upload selected report");submit.addActionListener(event->upload());upload.add(Ui.actions(choose,submit),BorderLayout.SOUTH);
        JPanel body=new JPanel(new BorderLayout(0,10));body.setOpaque(false);body.add(queueCard,BorderLayout.CENTER);body.add(upload,BorderLayout.SOUTH);
        setContent(body);refresh();
    }
    private void refresh(){load(()->controller.uploadQueue(user),rows->{queue=rows;model.setRowCount(0);for(LabRecord record:rows)model.addRow(new Object[]{record.id(),record.patientName(),record.testName(),record.labName(),record.date()+" "+record.time(),record.resultUploaded()?"Yes":"No"});setStatus(rows.isEmpty()?"No pending reports are assigned to your lab.":rows.size()+" pending report(s).",false);},"Loading lab uploads…");}
    private void chooseFile(){JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Select a lab report");chooser.setAcceptAllFileFilterUsed(false);chooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PDF or image (PDF, JPG, PNG)","pdf","jpg","jpeg","png"));if(chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION){file=chooser.getSelectedFile().toPath();selectedFile.setText(file.getFileName().toString());}}
    private void upload(){int row=table.getSelectedRow();if(row<0){form.error(new pulse.validation.ValidationException("record","Select a test from your upload queue."));return;}if(file==null){form.error(new pulse.validation.ValidationException("file","Choose the report file to upload."));return;}LabRecord record=queue.get(table.convertRowIndexToModel(row));load(()->{controller.upload(user,Long.toString(record.id()),reportDate.getText(),file);return true;},ok->{file=null;selectedFile.setText("No report selected");setStatus("Lab result uploaded and linked to patient record #"+record.patientId()+".",false);refresh();},"Checking and saving report…");}
}
