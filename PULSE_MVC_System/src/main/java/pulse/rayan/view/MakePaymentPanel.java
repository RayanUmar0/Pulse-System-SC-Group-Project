package pulse.rayan.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import pulse.common.model.LookupItem;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.DataTable;
import pulse.common.view.FormGrid;
import pulse.common.view.LookupComboBox;
import pulse.common.view.Popup;
import pulse.common.view.UiTask;
import pulse.rayan.controller.PaymentController;
import pulse.rayan.model.BillItem;
import pulse.rayan.model.Payment;

/**
 * Rayan - Use case: Make Payment (Patient). Clearly labelled DEMO: no real money is charged.
 * Call path: Pay -> onPayClicked() -> PaymentController.payItem(...) -> Payment.insert(...) -> receipt
 */
public class MakePaymentPanel extends BasePanel {
    private final PaymentController controller = new PaymentController();
    private final FormGrid form = new FormGrid(1);
    private final LookupComboBox item = new LookupComboBox("Select an unpaid appointment or lab test", false);
    private final JLabel amount = UiFactory.label("Rs. -", Theme.FONT_SECTION, Theme.NAVY);
    private final LookupComboBox method = new LookupComboBox("Select a payment method", false);
    private final JTextField wallet = UiFactory.textField(12);
    private final JLabel receipt = UiFactory.label("No receipt yet.");
    private final DataTable history = new DataTable("Payment ID", "For", "Method", "Amount (Rs.)", "Status", "Receipt", "Date");
    private final Map<Long, BillItem> unpaid = new HashMap<>();

    public MakePaymentPanel() {
        super("Make Payment", "Pay the fee of an appointment or lab test.");
        item.addActionListener(event -> showAmount());

        form.addFull(UiFactory.demoBadge("DEMO PAYMENT (no real money is charged)"));
        form.addField("item", "Pay for", true, item, "Only your unpaid items are listed");
        form.addField("amount", "Amount", false, amount, "Taken from the doctor's fee or the test price");
        form.addField("method", "Payment method", true, method, "Managed by the administrator");
        form.addField("wallet", "Wallet mobile number", true, wallet, "03XX-XXXXXXX (demo: ending in 0000 is declined)");
        JButton pay = UiFactory.primaryButton("Pay now");
        pay.addActionListener(event -> onPayClicked());
        form.addFull(UiFactory.buttonRow(pay));
        receipt.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        addSideBySide(new javax.swing.JComponent[] {
                UiFactory.card("Payment", "Pay the fee of an appointment or a lab test", form),
                UiFactory.card("Receipt", "Shown after a successful payment", receipt) }, 3, 2);
        addCard("My payments", "Every attempt, successful or failed", history);
    }

    @Override
    public void onShow() {
        UiTask.run(this, controller::loadMethods, methods -> { if (methods.isSuccess()) method.setItems(methods.getData()); });
        UiTask.run(this, controller::loadBillItems, result -> {
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            unpaid.clear();
            List<LookupItem> options = new ArrayList<>();
            long index = 1;
            for (BillItem b : result.getData()) {
                if (b.isPaid()) continue;
                unpaid.put(index, b);
                options.add(new LookupItem(index++, b.getDescription()));
            }
            item.setItems(options);
            showAmount();
            if (options.isEmpty()) showSuccess("Nothing to pay right now. Book an appointment or a lab test first.");
            loadHistory();
        });
    }

    private void showAmount() {
        BillItem chosen = unpaid.get(item.selectedId());
        amount.setText(chosen == null ? "Rs. -" : "Rs. " + chosen.getAmount().toPlainString());
    }

    private void loadHistory() {
        UiTask.run(this, controller::loadHistory, result -> {
            if (!result.isSuccess()) return;
            List<Object[]> rows = new ArrayList<>();
            for (Payment p : result.getData()) {
                rows.add(new Object[] { p.getId(), p.getDescription(), p.getMethod(), p.getAmount().toPlainString(),
                        p.getStatus(), p.getReceiptNumber(), p.getCreatedAt() });
            }
            history.setRows(rows, "No payments yet. Choose an item and click Pay now.");
        });
    }

    /** Asks the patient to confirm the amount (step 8), then calls the Controller. */
    private void onPayClicked() {
        BillItem chosen = unpaid.get(item.selectedId());
        String key = chosen == null ? "" : chosen.getKey();
        long chosenMethod = method.selectedId();
        String walletText = wallet.getText();
        if (chosen != null && !Popup.confirm(this, "Pay Rs. " + chosen.getAmount().toPlainString() + "?",
                chosen.getDescription() + ". This is a DEMO payment: no real money is charged.", "Yes, pay now", false)) return;
        UiTask.run(this, () -> controller.payItem(key, chosenMethod, walletText), result -> {
            form.showErrors(result.getFieldErrors());
            showOutcome(result, "Payment successful");
            if (result.isSuccess()) {
                Payment p = result.getData();
                receipt.setText("<html><div style='width:240px'><b style='font-size:13px'>Receipt " + p.getReceiptNumber()
                        + "</b> (DEMO)<br><br>For: " + p.getDescription()
                        + "<br>Amount: <b>Rs. " + p.getAmount().toPlainString() + "</b><br>Method: " + p.getMethod()
                        + "<br>Status: " + p.getStatus() + "</div></html>");
                wallet.setText("");
                String message = result.getMessage();
                onShow();
                showSuccess(message);
            } else {
                loadHistory();
            }
        });
    }
}
