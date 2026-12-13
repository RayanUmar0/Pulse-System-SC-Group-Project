package pulse.view.panels;

import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.view.Theme;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Compact start page with direct links only to actions available to the current role. */
public final class OverviewPanel extends JPanel {
    public OverviewPanel(UserAccount user, Consumer<String> navigate) {
        super(new BorderLayout(0,14));setBackground(Theme.PAGE);setBorder(javax.swing.BorderFactory.createEmptyBorder(20,22,20,22));
        JLabel heading=new JLabel("Welcome, "+user.name());heading.setFont(Theme.TITLE);heading.setForeground(Theme.NAVY);
        JLabel help=new JLabel("Choose an available task. Your role: "+user.role().name().replace('_',' ')+" · Account #"+user.id());help.setForeground(Theme.MUTED);
        JPanel titles=new JPanel(new BorderLayout(0,5));titles.setOpaque(false);titles.add(heading,BorderLayout.NORTH);titles.add(help,BorderLayout.CENTER);add(titles,BorderLayout.NORTH);
        JPanel grid=new JPanel(new GridLayout(0,3,12,12));grid.setOpaque(false);
        for(String[] item:items(user.role())){JPanel card=Ui.card(item[0]);JLabel description=new JLabel("<html><body style='width:220px'>"+item[1]+"</body></html>");description.setForeground(Theme.MUTED);JButton open=Ui.primary("Open");open.addActionListener(e->navigate.accept(item[2]));card.add(description,BorderLayout.CENTER);card.add(Ui.actions(open),BorderLayout.SOUTH);grid.add(card);}
        add(grid,BorderLayout.CENTER);
        JLabel note=new JLabel("Each screen sends form data to a role-checked controller. Prepared SQL runs in the repository layer.");note.setForeground(Theme.MUTED);add(note,BorderLayout.SOUTH);
    }
    private static List<String[]> items(Role role){return switch(role){
        case PATIENT->List.<String[]>of(new String[]{"Search doctor & book","Filter doctors, choose an open appointment time and confirm.","doctor-search"},new String[]{"Search lab tests","Find CBC and other tests; select a result to see instructions and book.","lab-search"},new String[]{"My appointments","Review confirmed bookings and cancel eligible unpaid appointments.","appointments"},new String[]{"Lab results","Open reports uploaded to your patient account.","lab-results"},new String[]{"Payments","Record a demo payment and review receipts.","payments"},new String[]{"My profile","Maintain contact details and a normalized address.","profile"},new String[]{"Disease information","Browse symptoms, description and care information.","disease-info"},new String[]{"Consultation history","Review diagnosis notes linked to your appointments.","consultation-history"});
        case DOCTOR->List.<String[]>of(new String[]{"My schedule","Add future slots and change unbooked availability.","schedule"},new String[]{"Appointments","Review patient appointments assigned to you.","appointments"},new String[]{"Online diagnosis","Record attendance, diagnosis, disease and prescription.","diagnosis"},new String[]{"Patient lab results","Open reports only for your own patients.","lab-results"},new String[]{"Doctor profile","Maintain specialty, numeric experience, fee and location.","profile"},new String[]{"Disease information","Browse the disease catalogue.","disease-info"},new String[]{"Consultation history","Review diagnosis records you have saved.","consultation-history"});
        case LAB_TECHNICIAN->List.<String[]>of(new String[]{"Upload lab results","Select an assigned test and upload its PDF/JPG/PNG report.","lab-upload"});
        case ADMIN->List.<String[]>of(new String[]{"User accounts","Create accounts, manage roles/status and review account history.","accounts"},new String[]{"Lab test catalogue","Add or update tests, prices, preparation instructions and availability.","lab-catalogue"},new String[]{"Disease catalogue","Maintain information used by search and online diagnosis.","disease-info"});
    };}
}
