package pulse.view;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import pulse.controller.AuthenticationController;
import pulse.model.entity.Domain.Role;
import pulse.validation.ValidationException;

/** Login, patient/doctor registration and first-admin setup screens. */
public final class AuthPanel extends JPanel {
    private final MainFrame frame;
    private final AuthenticationController controller = new AuthenticationController();
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTextField loginEmail = Ui.field(28);
    private final JPasswordField loginPassword = Ui.password(28);
    private final JLabel loginMessage = Ui.status();
    private final JTextField registerName = Ui.field(28);
    private final JTextField registerEmail = Ui.field(28);
    private final JPasswordField registerPassword = Ui.password(28);
    private final JPasswordField registerConfirm = Ui.password(28);
    private final JComboBox<String> registerRole = Ui.combo("PATIENT","DOCTOR");
    private final JLabel registerMessage = Ui.status();
    private final JTextField adminName = Ui.field(28);
    private final JTextField adminEmail = Ui.field(28);
    private final JPasswordField adminPassword = Ui.password(28);
    private final JPasswordField adminConfirm = Ui.password(28);
    private final JLabel adminMessage = Ui.status();
    private JButton loginButton;
    private JButton registerButton;
    private JButton adminButton;

    public AuthPanel(MainFrame frame) {
        this.frame=frame;
        setLayout(new BorderLayout());
        setBackground(Theme.PAGE);
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(34,24,34,24));
        JPanel card = Ui.card(null);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(26,30,26,30)));
        JLabel brand = new JLabel("PULSE  |  Health Information System");
        brand.setFont(Theme.TITLE); brand.setForeground(Theme.NAVY);
        JLabel intro = new JLabel("Appointments, laboratory services and patient records in one place.");
        intro.setForeground(Theme.MUTED);
        JPanel title = new JPanel(new BorderLayout(0,5)); title.setOpaque(false);
        title.add(brand,BorderLayout.NORTH); title.add(intro,BorderLayout.CENTER);
        card.add(title,BorderLayout.NORTH);
        tabs.addTab("Sign in",loginPanel());
        tabs.addTab("Create account",registrationPanel());
        card.add(tabs,BorderLayout.CENTER);
        center.add(card,BorderLayout.CENTER);
        JPanel wrapper = new JPanel(new BorderLayout()); wrapper.setOpaque(false);
        wrapper.add(center,BorderLayout.CENTER);
        add(wrapper,BorderLayout.CENTER);
        initializeDatabaseUi();
    }

    private JPanel loginPanel() {
        JPanel panel = new JPanel(new BorderLayout(0,12)); panel.setOpaque(false);
        JPanel fields = form();
        addField(fields,0,"Email address",loginEmail);
        addField(fields,1,"Password",loginPassword);
        JLabel hint = new JLabel("All roles use this sign-in screen. Lab Technician accounts are created by an Administrator.");
        hint.setForeground(Theme.MUTED);
        panel.add(fields,BorderLayout.NORTH);
        JPanel bottom = new JPanel(new BorderLayout(0,8)); bottom.setOpaque(false);
        bottom.add(hint,BorderLayout.NORTH);
        loginButton=Ui.primary("Sign in");loginButton.addActionListener(e->signIn());
        bottom.add(Ui.actions(loginButton),BorderLayout.CENTER);
        bottom.add(loginMessage,BorderLayout.SOUTH);
        panel.add(bottom,BorderLayout.SOUTH);
        return panel;
    }

    private JPanel registrationPanel() {
        JPanel panel = new JPanel(new BorderLayout(0,12)); panel.setOpaque(false);
        JPanel fields=form();
        addField(fields,0,"Full name",registerName); addField(fields,1,"Email",registerEmail);
        addField(fields,2,"Account type",registerRole); addField(fields,3,"Password",registerPassword);
        addField(fields,4,"Confirm password",registerConfirm);
        JLabel hint=new JLabel("Patient and Doctor accounts can register here. Lab Technician and Administrator accounts are created by an administrator.");
        hint.setForeground(Theme.MUTED);
        panel.add(fields,BorderLayout.NORTH);
        JPanel bottom=new JPanel(new BorderLayout(0,8));bottom.setOpaque(false);bottom.add(hint,BorderLayout.NORTH);
        registerButton=Ui.primary("Create account");registerButton.addActionListener(e->register());
        bottom.add(Ui.actions(registerButton),BorderLayout.CENTER);bottom.add(registerMessage,BorderLayout.SOUTH);
        panel.add(bottom,BorderLayout.SOUTH);return panel;
    }

    private JPanel adminPanel() {
        JPanel panel=new JPanel(new BorderLayout(0,12));panel.setOpaque(false);
        JPanel fields=form();
        addField(fields,0,"Administrator name",adminName);addField(fields,1,"Email",adminEmail);
        addField(fields,2,"Password",adminPassword);addField(fields,3,"Confirm password",adminConfirm);
        JLabel hint=new JLabel("Create the first administrator account for this database. This option disappears after setup.");
        hint.setForeground(Theme.MUTED);panel.add(fields,BorderLayout.NORTH);
        JPanel bottom=new JPanel(new BorderLayout(0,8));bottom.setOpaque(false);bottom.add(hint,BorderLayout.NORTH);
        adminButton=Ui.primary("Set up administrator");adminButton.addActionListener(e->createFirstAdmin());
        bottom.add(Ui.actions(adminButton),BorderLayout.CENTER);bottom.add(adminMessage,BorderLayout.SOUTH);
        panel.add(bottom,BorderLayout.SOUTH);return panel;
    }

    private void signIn() {
        char[] password=loginPassword.getPassword();
        String email=loginEmail.getText();
        runBackground(loginButton,loginMessage,"Signing in…",()->controller.login(email,password),user->{
            clearPasswordFields();
            frame.signedIn(user);
        },password);
    }

    private void register() {
        char[] password=registerPassword.getPassword(), confirm=registerConfirm.getPassword();
        String name=registerName.getText(),email=registerEmail.getText();Role role=Role.valueOf(String.valueOf(registerRole.getSelectedItem()));
        runBackground(registerButton,registerMessage,"Creating account…",()->controller.register(name,email,password,confirm,role),id->{
            loginEmail.setText(email.trim());clearPasswordFields();tabs.setSelectedIndex(0);
            Ui.message(loginMessage,"Account created (ID "+id+"). Sign in to complete your profile.",false);
        },password,confirm);
    }

    private void createFirstAdmin() {
        char[] password=adminPassword.getPassword(), confirm=adminConfirm.getPassword();
        String name=adminName.getText(),email=adminEmail.getText();
        runBackground(adminButton,adminMessage,"Creating administrator…",()->controller.createFirstAdmin(name,email,password,confirm),id->{
            loginEmail.setText(email.trim());clearPasswordFields();tabs.setSelectedIndex(0);
            Ui.message(loginMessage,"Administrator created (ID "+id+"). Sign in to continue.",false);
            setSetupTab(false);
        },password,confirm);
    }

    private void initializeDatabaseUi() {
        loginMessage.setText("Connecting to PULSE database…");
        new SwingWorker<Boolean,Void>() {
            @Override protected Boolean doInBackground() throws Exception {
                return controller.prepareApplication();
            }
            @Override protected void done() {
                try { setSetupTab(get());Ui.message(loginMessage,"Database ready. Sign in or create a patient/doctor account.",false); }
                catch(Exception exception){Throwable cause=exception.getCause()==null?exception:exception.getCause();String message=cause.getMessage();Ui.message(loginMessage,"Database setup needed. Run database/schema.sql and configure config/db.properties. "+(message==null?"":message),true);}
            }
        }.execute();
    }

    private void setSetupTab(boolean needed) {
        int index=tabs.indexOfTab("First administrator");
        if(needed&&index<0)tabs.addTab("First administrator",adminPanel());
        else if(!needed&&index>=0)tabs.removeTabAt(index);
    }

    private <T> void runBackground(JButton button,JLabel message,String working,Callable<T> operation,Consumer<T> success,char[]... secrets) {
        button.setEnabled(false);Ui.message(message,working,false);
        new SwingWorker<T,Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }
            @Override protected void done() {
                try { success.accept(get()); }
                catch(Exception exception){Throwable cause=exception.getCause();Ui.message(message,userMessage(cause instanceof Exception e?e:exception),true);}
                finally { button.setEnabled(true);for(char[] secret:secrets)java.util.Arrays.fill(secret,'\0'); }
            }
        }.execute();
    }

    public void clearPasswordFields() {
        loginPassword.setText("");registerPassword.setText("");registerConfirm.setText("");
        adminPassword.setText("");adminConfirm.setText("");
    }

    private JPanel form() {
        JPanel panel=new JPanel(new GridBagLayout());panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(20,0,14,0));
        return panel;
    }

    private void addField(JPanel panel,int row,String label,java.awt.Component field) {
        GridBagConstraints c=new GridBagConstraints();c.gridy=row;c.gridx=0;c.anchor=GridBagConstraints.LINE_START;
        c.insets=new Insets(5,2,5,14);javax.swing.JLabel caption=new JLabel(label);caption.setFont(Theme.LABEL);caption.setForeground(Theme.TEXT);panel.add(caption,c);
        c.gridx=1;c.weightx=1;c.fill=GridBagConstraints.NONE;c.anchor=GridBagConstraints.LINE_START;c.insets=new Insets(5,0,5,0);panel.add(field,c);
    }

    private String userMessage(Exception exception) {
        if (exception instanceof ValidationException) return exception.getMessage();
        String message=exception.getMessage();
        return message==null?"Unable to complete request. Check the database connection.":message;
    }
}
