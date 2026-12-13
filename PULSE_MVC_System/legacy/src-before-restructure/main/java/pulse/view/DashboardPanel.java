package pulse.view;

import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.view.panels.AccountsPanel;
import pulse.view.panels.AppointmentsPanel;
import pulse.view.panels.ConsultationHistoryPanel;
import pulse.view.panels.ConsultationPanel;
import pulse.view.panels.DiseasePanel;
import pulse.view.panels.DoctorSearchPanel;
import pulse.view.panels.LabResultsPanel;
import pulse.view.panels.LabSearchPanel;
import pulse.view.panels.LabCataloguePanel;
import pulse.view.panels.LabUploadPanel;
import pulse.view.panels.OverviewPanel;
import pulse.view.panels.PaymentPanel;
import pulse.view.panels.ProfilePanel;
import pulse.view.panels.SchedulePanel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Role-aware navigation shell; each feature panel is recreated when opened to refresh DB state. */
public final class DashboardPanel extends JPanel {
    private final MainFrame frame;
    private final UserAccount user;
    private final CardLayout cards=new CardLayout();
    private final JPanel content=new JPanel(cards);
    private final JPanel navigation=new JPanel();
    private final Map<String,JButton> navButtons=new LinkedHashMap<>();
    private final Map<String,String> labels=new LinkedHashMap<>();

    public DashboardPanel(MainFrame frame,UserAccount user){
        super(new BorderLayout());this.frame=frame;this.user=user;setBackground(Theme.PAGE);
        add(header(),BorderLayout.NORTH);
        navigation.setLayout(new javax.swing.BoxLayout(navigation,javax.swing.BoxLayout.Y_AXIS));navigation.setBackground(Theme.NAVY);navigation.setBorder(BorderFactory.createEmptyBorder(14,10,12,10));navigation.setPreferredSize(new Dimension(228,700));
        JLabel menuTitle=new JLabel("PULSE WORKSPACE");menuTitle.setForeground(Theme.WHITE);menuTitle.setFont(Theme.LABEL);menuTitle.setBorder(BorderFactory.createEmptyBorder(4,8,12,4));navigation.add(menuTitle);
        for(NavItem item:navItems(user.role())){JButton button=new JButton(item.label);button.setFont(Theme.LABEL);button.setHorizontalAlignment(JButton.LEFT);button.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));button.setPreferredSize(new Dimension(200,40));button.setFocusPainted(false);button.setBorder(BorderFactory.createEmptyBorder(8,10,8,8));button.setBackground(Theme.NAVY);button.setForeground(Theme.WHITE);button.addActionListener(event->showPage(item.id));navigation.add(button);navigation.add(javax.swing.Box.createVerticalStrut(5));navButtons.put(item.id,button);labels.put(item.id,item.label);}
        JPanel workArea=new JPanel(new BorderLayout());workArea.setBackground(Theme.PAGE);workArea.add(content,BorderLayout.CENTER);
        add(navigation,BorderLayout.WEST);add(workArea,BorderLayout.CENTER);showPage("overview");
    }
    private JPanel header(){JPanel bar=new JPanel(new BorderLayout());bar.setBackground(Theme.BLUE);bar.setBorder(BorderFactory.createEmptyBorder(12,18,12,18));JLabel brand=new JLabel("PULSE  /  HEALTH INFORMATION SYSTEM");brand.setFont(Theme.LABEL);brand.setForeground(Theme.WHITE);bar.add(brand,BorderLayout.WEST);JPanel account=new JPanel(new BorderLayout(10,0));account.setOpaque(false);JLabel who=new JLabel(user.name()+"  ·  "+user.role().name().replace('_',' '));who.setFont(Theme.LABEL);who.setForeground(Theme.WHITE);JButton signOut=Ui.secondary("Sign out");signOut.addActionListener(event->frame.signedOut());account.add(who,BorderLayout.CENTER);account.add(signOut,BorderLayout.EAST);bar.add(account,BorderLayout.EAST);return bar;}
    public void showPage(String id){if(!labels.containsKey(id))id="overview";content.removeAll();JPanel page=makePage(id);content.add(page,id);cards.show(content,id);for(Map.Entry<String,JButton> entry:navButtons.entrySet()){boolean selected=entry.getKey().equals(id);entry.getValue().setBackground(selected?Theme.BLUE_LIGHT:Theme.NAVY);entry.getValue().setForeground(selected?Theme.NAVY:Theme.WHITE);}content.revalidate();content.repaint();}
    private JPanel makePage(String id){return switch(id){
        case "overview"->new OverviewPanel(user,this::showPage);
        case "doctor-search"->new DoctorSearchPanel(user);
        case "appointments"->new AppointmentsPanel(user);
        case "lab-search"->new LabSearchPanel(user,this::showPage);
        case "lab-catalogue"->new LabCataloguePanel(user);
        case "lab-results"->new LabResultsPanel(user);
        case "payments"->new PaymentPanel(user);
        case "profile"->new ProfilePanel(user);
        case "schedule"->new SchedulePanel(user);
        case "lab-upload"->new LabUploadPanel(user);
        case "diagnosis"->new ConsultationPanel(user);
        case "consultation-history"->new ConsultationHistoryPanel(user);
        case "disease-info"->new DiseasePanel(user);
        case "accounts"->new AccountsPanel(user);
        default->new OverviewPanel(user,this::showPage);
    };}
    private static List<NavItem> navItems(Role role){List<NavItem> items=new ArrayList<>();items.add(new NavItem("overview","Overview"));switch(role){
        case PATIENT->{items.add(new NavItem("doctor-search","Search Doctor & Book"));items.add(new NavItem("appointments","My Appointments"));items.add(new NavItem("lab-search","Search Lab Tests"));items.add(new NavItem("lab-results","View Lab Results"));items.add(new NavItem("payments","Payments"));items.add(new NavItem("disease-info","Disease Information"));items.add(new NavItem("consultation-history","Consultation History"));items.add(new NavItem("profile","Patient Profile"));}
        case DOCTOR->{items.add(new NavItem("schedule","Manage Schedule"));items.add(new NavItem("appointments","Appointments"));items.add(new NavItem("diagnosis","Online Diagnosis"));items.add(new NavItem("lab-results","Patient Lab Results"));items.add(new NavItem("disease-info","Disease Information"));items.add(new NavItem("consultation-history","Consultation History"));items.add(new NavItem("profile","Doctor Profile"));}
        case LAB_TECHNICIAN->items.add(new NavItem("lab-upload","Upload Lab Results"));
        case ADMIN->{items.add(new NavItem("accounts","Manage User Accounts"));items.add(new NavItem("lab-catalogue","Lab Test Catalogue"));items.add(new NavItem("disease-info","Disease Information"));}
    }return items;}
    private record NavItem(String id,String label){}
}
