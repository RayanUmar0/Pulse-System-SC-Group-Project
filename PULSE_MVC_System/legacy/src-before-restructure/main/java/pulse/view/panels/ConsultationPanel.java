package pulse.view.panels;

import pulse.controller.ConsultationController;
import pulse.controller.DiseaseController;
import pulse.model.entity.Domain.Consultation;
import pulse.model.entity.Domain.Disease;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Doctor's online appointment assessment, disease link and optional prescription. */
public final class ConsultationPanel extends PanelBase {
    private final ConsultationController consultations=new ConsultationController();
    private final DiseaseController diseases=new DiseaseController();
    private final JComboBox<AppointmentChoice> appointment=Ui.combo();
    private final JComboBox<String> attendance=Ui.combo("PRESENT","ABSENT");
    private final JComboBox<DiseaseChoice> disease=Ui.combo();
    private final JTextArea symptoms=Ui.area(2,28),diagnosis=Ui.area(2,28),advice=Ui.area(2,28),instructions=Ui.area(2,28);
    private final JTextField medicine=Ui.field(20);
    private javax.swing.JButton save;
    public ConsultationPanel(pulse.model.entity.Domain.UserAccount user){
        super(user,"Online diagnosis","Assess an online appointment that has reached its scheduled time. Mark attendance and save diagnosis, disease link or prescription.");
        attendance.addActionListener(event->setPresentFields());
        JPanel formCard=Ui.card("Assessment");JPanel fields=Ui.grid();
        Ui.row(fields,0,"Appointment",appointment);Ui.row(fields,1,"Attendance",attendance);
        Ui.row(fields,2,"Patient symptoms",new JScrollPane(symptoms));Ui.row(fields,3,"Diagnosis",new JScrollPane(diagnosis));
        Ui.row(fields,4,"Doctor advice",new JScrollPane(advice));Ui.row(fields,5,"Related disease",disease);
        Ui.row(fields,6,"Medicine (optional)",medicine);Ui.row(fields,7,"Medicine directions",new JScrollPane(instructions));
        formCard.add(fields,BorderLayout.CENTER);save=Ui.primary("Save assessment");save.addActionListener(event->save());
        javax.swing.JButton refresh=Ui.secondary("Refresh appointments");refresh.addActionListener(event->loadData());formCard.add(Ui.actions(save,refresh),BorderLayout.SOUTH);
        form.bind("appointment",appointment);form.bind("attendance",attendance);form.bind("symptoms",symptoms);form.bind("diagnosis",diagnosis);form.bind("advice",advice);form.bind("diseaseId",disease);form.bind("medicine",medicine);form.bind("instructions",instructions);
        setContent(formCard);setPresentFields();loadData();
    }
    private void loadData(){load(()->new Data(consultations.readyAppointments(user),diseases.allForDiagnosis(user)),data->{appointment.removeAllItems();for(Consultation c:data.appointments)appointment.addItem(new AppointmentChoice(c));disease.removeAllItems();disease.addItem(new DiseaseChoice(null,"No disease link"));for(Disease d:data.diseases)disease.addItem(new DiseaseChoice(d.id(),d.name()));setStatus(data.appointments.isEmpty()?"No online appointments are ready for assessment.":data.appointments.size()+" appointment(s) ready. Select one to complete the assessment.",false);save.setEnabled(!data.appointments.isEmpty());},"Loading appointments and disease list…");}
    private void save(){AppointmentChoice selected=(AppointmentChoice)appointment.getSelectedItem();if(selected==null){form.error(new pulse.validation.ValidationException("appointment","Select a ready online appointment."));return;}DiseaseChoice selectedDisease=(DiseaseChoice)disease.getSelectedItem();String diseaseId=selectedDisease==null||selectedDisease.id==null?"":Long.toString(selectedDisease.id);load(()->{consultations.save(user,Long.toString(selected.appointmentId),String.valueOf(attendance.getSelectedItem()),symptoms.getText(),diagnosis.getText(),advice.getText(),diseaseId,medicine.getText(),instructions.getText());return true;},ok->{setStatus("Assessment saved and linked to the appointment.",false);symptoms.setText("");diagnosis.setText("");advice.setText("");medicine.setText("");instructions.setText("");loadData();},"Validating and saving diagnosis…");}
    private void setPresentFields(){boolean present="PRESENT".equals(attendance.getSelectedItem());symptoms.setEnabled(present);diagnosis.setEnabled(present);advice.setEnabled(present);disease.setEnabled(present);medicine.setEnabled(present);instructions.setEnabled(present);}
    private record Data(List<Consultation> appointments,List<Disease> diseases){}
    private record AppointmentChoice(long appointmentId,String label){AppointmentChoice(Consultation c){this(c.appointmentId(),"#"+c.appointmentId()+" · "+c.patientName()+" · "+c.appointmentDate());}@Override public String toString(){return label;}}
    private record DiseaseChoice(Long id,String name){@Override public String toString(){return name;}}
}
