package pulse.view.panels;

import pulse.controller.ProfileController;
import pulse.model.entity.Domain.Profile;
import pulse.model.entity.Domain.Role;
import pulse.view.Ui;
import pulse.view.SpecialtyOptions;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Patient or doctor profile editor; location fields are stored in the normalized location table. */
public final class ProfilePanel extends PanelBase {
    private final ProfileController controller = new ProfileController();
    private final JTextField name=Ui.field(22), phone=Ui.field(18), dateOfBirth=Ui.field(12),
            qualifications=Ui.field(22), experience=Ui.field(8), fee=Ui.field(12), city=Ui.field(18), region=Ui.field(18);
    private final JComboBox<String> specialty=Ui.combo(SpecialtyOptions.common().toArray(String[]::new));
    private final JTextArea address=Ui.area(2,22);
    private final javax.swing.JLabel email = new javax.swing.JLabel();
    private final javax.swing.JPanel fields = Ui.grid();
    private int row;

    public ProfilePanel(pulse.model.entity.Domain.UserAccount user) {
        super(user, user.role()==Role.DOCTOR?"Doctor profile":"Patient profile", "Update account details and save your address in the separate location record.");
        email.setText(user.email());
        specialty.setEditable(true);
        specialty.setToolTipText("Choose a suggested specialty or type another one.");
        addField("Account email", email); addField("Full name",name); addField("Mobile (03xxxxxxxxx)",phone);
        if(user.role()==Role.PATIENT) addField("Date of birth (YYYY-MM-DD)",dateOfBirth);
        else { addField("Specialty",specialty); addField("Qualifications",qualifications); addField("Experience (0–70 years)",experience); addField("Consultation fee (Rs)",fee); }
        addField("Street address",new JScrollPane(address)); addField("City",city); addField("Region / province",region);
        JPanel card=Ui.card("Profile information");card.add(fields,BorderLayout.CENTER);
        javax.swing.JButton save=Ui.primary("Save profile");save.addActionListener(event->save());
        javax.swing.JButton reload=Ui.secondary("Reload");reload.addActionListener(event->loadProfile());
        card.add(Ui.actions(save,reload),BorderLayout.SOUTH); setContent(card);
        form.bind("name",name);form.bind("contact",phone);form.bind("dateOfBirth",dateOfBirth);
        form.bind("specialty",specialty);form.bind("qualifications",qualifications);form.bind("experience",experience);
        form.bind("fee",fee);form.bind("address",address);form.bind("city",city);form.bind("region",region);
        loadProfile();
    }

    private void addField(String label, java.awt.Component component){Ui.row(fields,row++,label,component);}
    private void loadProfile(){load(()->controller.load(user),profile->{if(profile==null){setStatus("Profile record is missing. Contact an administrator.",true);return;}fill(profile);setStatus("Profile loaded. Complete the required fields and save.",false);},"Loading profile…");}
    private void fill(Profile p){name.setText(text(p.name()));phone.setText(text(p.contact()));dateOfBirth.setText(p.dateOfBirth()==null?"":p.dateOfBirth().toString());address.setText(text(p.address()));city.setText(text(p.city()));region.setText(text(p.region()));specialty.setSelectedItem(text(p.specialty()));qualifications.setText(text(p.qualifications()));experience.setText(p.experienceYears()==null?"":p.experienceYears().toString());fee.setText(p.fee()==null?"":p.fee().toPlainString());}
    private void save(){if(user.role()==Role.PATIENT)load(()->{controller.savePatient(user,name.getText(),phone.getText(),dateOfBirth.getText(),address.getText(),city.getText(),region.getText());return true;},ok->setStatus("Patient profile saved.",false),"Validating and saving profile…");else load(()->{controller.saveDoctor(user,name.getText(),phone.getText(),specialtyValue(),qualifications.getText(),experience.getText(),fee.getText(),address.getText(),city.getText(),region.getText());return true;},ok->setStatus("Doctor profile saved and now visible in doctor search.",false),"Validating and saving profile…");}
    private String specialtyValue(){Object value=specialty.getEditor().getItem();return value==null?"":value.toString().trim();}
    private static String text(String value){return value==null?"":value;}
}
