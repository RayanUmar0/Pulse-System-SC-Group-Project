package pulse.view.panels;

import pulse.controller.PaymentController;
import pulse.model.entity.Domain.BillableItem;
import pulse.model.entity.Domain.PaymentRecord;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Records classroom/demo payments for confirmed bookings; it does not contact a payment gateway. */
public final class PaymentPanel extends PanelBase {
    private final PaymentController controller=new PaymentController();
    private final DefaultTableModel dueModel=Ui.tableModel("Type","Booking ID","Description","Date","Amount (Rs)","Status");
    private final DefaultTableModel historyModel=Ui.tableModel("Payment ID","Description","Method","Amount (Rs)","Status","Receipt","Date");
    private final JTable dueTable=Ui.table(dueModel),historyTable=Ui.table(historyModel);
    private final JComboBox<String> method=Ui.combo("Cash","JazzCash Demo","EasyPaisa Demo","Bank Transfer Demo");
    private final JTextField mobile=Ui.field(14),reference=Ui.field(16);
    private List<BillableItem> due=new ArrayList<>();
    public PaymentPanel(pulse.model.entity.Domain.UserAccount user){
        super(user,"Payments","Choose one unpaid booking. Demo transactions are recorded locally in the database; no real payment is taken.");
        form.bind("booking",dueTable);form.bind("method",method);form.bind("mobile",mobile);form.bind("reference",reference);
        JPanel dueCard=Ui.card("Unpaid confirmed bookings");dueCard.add(new JScrollPane(dueTable),BorderLayout.CENTER);
        JPanel fields=Ui.grid();Ui.row(fields,0,"Payment method",method);Ui.row(fields,1,"Mobile (digital payments)",mobile);Ui.row(fields,2,"Demo transaction reference",reference);
        javax.swing.JButton pay=Ui.primary("Record demo payment");pay.addActionListener(event->pay());javax.swing.JButton refresh=Ui.secondary("Refresh");refresh.addActionListener(event->refresh());
        javax.swing.JPanel bottom=new javax.swing.JPanel(new BorderLayout(0,6));bottom.setOpaque(false);bottom.add(fields,BorderLayout.CENTER);bottom.add(Ui.actions(pay,refresh),BorderLayout.SOUTH);dueCard.add(bottom,BorderLayout.SOUTH);
        JPanel history=Ui.card("Payment history");history.add(new JScrollPane(historyTable),BorderLayout.CENTER);
        javax.swing.JTabbedPane tabs=new javax.swing.JTabbedPane();tabs.addTab("Amount due",dueCard);tabs.addTab("Payment history",history);setContent(tabs);refresh();
    }
    private void refresh(){load(()->new PaymentData(controller.unpaidItems(user),controller.history(user)),data->{due=data.due;dueModel.setRowCount(0);for(BillableItem item:due)dueModel.addRow(new Object[]{item.targetType(),item.targetId(),item.description(),item.date(),item.amount(),item.status()});historyModel.setRowCount(0);for(PaymentRecord p:data.history)historyModel.addRow(new Object[]{p.id(),p.description(),p.method(),p.amount(),p.status(),p.receipt(),p.createdAt()});setStatus(due.size()+" unpaid booking(s); "+data.history.size()+" completed transaction(s).",false);},"Loading payments…");}
    private void pay(){int row=dueTable.getSelectedRow();if(row<0){form.error(new pulse.validation.ValidationException("booking","Select an unpaid booking first."));return;}BillableItem item=due.get(dueTable.convertRowIndexToModel(row));load(()->controller.pay(user,item.targetType(),Long.toString(item.targetId()),String.valueOf(method.getSelectedItem()),mobile.getText(),reference.getText()),receipt->{setStatus("Demo payment saved. Receipt: "+receipt,false);reference.setText("");refresh();},"Validating and recording payment…");}
    private record PaymentData(List<BillableItem> due,List<PaymentRecord> history){}
}
