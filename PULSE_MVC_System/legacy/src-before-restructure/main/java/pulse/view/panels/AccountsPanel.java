package pulse.view.panels;

import pulse.controller.AccountAdminController;
import pulse.model.entity.Domain.AccountChange;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Administrator account management with role checks and a change-history dialog. */
public final class AccountsPanel extends PanelBase {
    private final AccountAdminController controller=new AccountAdminController();
    private final JTextField query=Ui.field(20),id=Ui.field(8),name=Ui.field(18),email=Ui.field(24);
    private final JPasswordField password=Ui.password(18),confirm=Ui.password(18);
    private final JComboBox<String> role=Ui.combo("PATIENT","DOCTOR","LAB_TECHNICIAN","ADMIN"),state=Ui.combo("ACTIVE","INACTIVE");
    private final JComboBox<LabChoice> lab=Ui.combo();
    private final DefaultTableModel model=Ui.tableModel("ID","Name","Email","Role","Status");
    private final JTable table=Ui.table(model);
    private List<UserAccount> accounts=new ArrayList<>();
    public AccountsPanel(pulse.model.entity.Domain.UserAccount user){
        super(user,"Manage user accounts","Create accounts, change roles or activate/deactivate accounts. Lab technicians must be assigned to a laboratory.");
        JPanel search=Ui.card("Account search");JPanel searchRow=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));searchRow.setOpaque(false);searchRow.add(new javax.swing.JLabel("Name, email or ID"));searchRow.add(query);javax.swing.JButton find=Ui.primary("Search");find.addActionListener(event->refresh());searchRow.add(find);search.add(searchRow,BorderLayout.CENTER);
        JPanel results=Ui.card("Accounts");results.add(new JScrollPane(table),BorderLayout.CENTER);
        javax.swing.JButton changeLog=Ui.secondary("View selected account history");changeLog.addActionListener(event->history());results.add(Ui.actions(changeLog),BorderLayout.SOUTH);
        JPanel body=new JPanel(new BorderLayout(0,10));body.setOpaque(false);body.add(search,BorderLayout.NORTH);body.add(results,BorderLayout.CENTER);body.add(editor(),BorderLayout.SOUTH);
        role.addActionListener(event->lab.setEnabled("LAB_TECHNICIAN".equals(role.getSelectedItem())));lab.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(event->{if(!event.getValueIsAdjusting())fillSelected();});
        form.bind("user",id);form.bind("name",name);form.bind("email",email);form.bind("role",role);form.bind("status",state);form.bind("laboratory",lab);form.bind("password",password);form.bind("confirmPassword",confirm);
        setContent(body);loadLabs();refresh();
    }
    private java.awt.Component editor(){JPanel card=Ui.card("Create or update account");JPanel fields=Ui.grid();Ui.row(fields,0,"Account ID (blank to create)",id);Ui.row(fields,1,"Full name",name);Ui.row(fields,2,"Email",email);Ui.row(fields,3,"Role",role);Ui.row(fields,4,"Status",state);Ui.row(fields,5,"Laboratory (technician only)",lab);Ui.row(fields,6,"Temporary password (new account)",password);Ui.row(fields,7,"Confirm password",confirm);card.add(fields,BorderLayout.CENTER);javax.swing.JButton create=Ui.primary("Create account");create.addActionListener(event->create());javax.swing.JButton update=Ui.secondary("Update selected account");update.addActionListener(event->update());javax.swing.JButton clear=Ui.secondary("Clear");clear.addActionListener(event->clear());card.add(Ui.actions(create,update,clear),BorderLayout.SOUTH);return card;}
    private void loadLabs(){load(()->controller.laboratories(user),rows->{lab.removeAllItems();lab.addItem(new LabChoice("","Select a laboratory"));for(String[] item:rows)lab.addItem(new LabChoice(item[0],item[1]));},"Loading laboratories…");}
    private void refresh(){load(()->controller.search(user,query.getText()),rows->{accounts=rows;model.setRowCount(0);for(UserAccount account:rows)model.addRow(new Object[]{account.id(),account.name(),account.email(),account.role(),account.active()?"ACTIVE":"INACTIVE"});setStatus(rows.size()+" account(s) found.",false);},"Searching accounts…");}
    private void create(){LabChoice selected=(LabChoice)lab.getSelectedItem();char[] p=password.getPassword(),c=confirm.getPassword();load(()->{try{return controller.create(user,name.getText(),email.getText(),new String(p),new String(c),String.valueOf(role.getSelectedItem()),selected==null?"":selected.id);}finally{java.util.Arrays.fill(p,'\0');java.util.Arrays.fill(c,'\0');}},created->{setStatus("Account #"+created+" created.",false);clear();refresh();},"Validating and creating account…");}
    private void update(){if(id.getText().isBlank()){form.error(new pulse.validation.ValidationException("user","Select an account from the list or enter its ID."));return;}LabChoice selected=(LabChoice)lab.getSelectedItem();load(()->{controller.update(user,id.getText(),name.getText(),email.getText(),String.valueOf(role.getSelectedItem()),String.valueOf(state.getSelectedItem()),selected==null?"":selected.id);return true;},ok->{setStatus("Account updated; the change was recorded.",false);refresh();},"Validating and updating account…");}
    private void fillSelected(){int row=table.getSelectedRow();if(row<0)return;UserAccount account=accounts.get(table.convertRowIndexToModel(row));id.setText(Long.toString(account.id()));name.setText(account.name());email.setText(account.email());role.setSelectedItem(account.role().name());state.setSelectedItem(account.active()?"ACTIVE":"INACTIVE");password.setText("");confirm.setText("");}
    private void clear(){table.clearSelection();id.setText("");name.setText("");email.setText("");role.setSelectedItem("PATIENT");state.setSelectedItem("ACTIVE");lab.setSelectedIndex(0);password.setText("");confirm.setText("");}
    private void history(){int row=table.getSelectedRow();if(row<0){form.error(new pulse.validation.ValidationException("user","Select an account first."));return;}UserAccount selected=accounts.get(table.convertRowIndexToModel(row));load(()->controller.history(user,Long.toString(selected.id())),changes->{DefaultTableModel historyModel=Ui.tableModel("Log ID","Admin","Action","Changed at");for(AccountChange change:changes)historyModel.addRow(new Object[]{change.id(),change.name()+" · "+change.email(),change.action(),change.changedAt()});JTable historyTable=Ui.table(historyModel);javax.swing.JOptionPane.showMessageDialog(this,new JScrollPane(historyTable),"Change history · account #"+selected.id(),javax.swing.JOptionPane.INFORMATION_MESSAGE);},"Loading account history…");}
    private record LabChoice(String id,String label){@Override public String toString(){return label;}}
}
