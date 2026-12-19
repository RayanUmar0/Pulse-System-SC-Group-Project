package pulse.rayan.controller;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import pulse.common.db.DbErrors;
import pulse.common.model.LookupItem;
import pulse.common.model.LookupList;
import pulse.common.result.Result;
import pulse.common.session.Role;
import pulse.common.session.SessionContext;
import pulse.common.validation.Validator;
import pulse.rayan.model.BillItem;
import pulse.rayan.model.Payment;

/**
 * Rayan - Use case: Make Payment (Patient). DEMO PAYMENT: no real money is charged and no bank is contacted.
 * Call path: MakePaymentPanel.onPayClicked() -> payItem(...) -> Validator -> demo gateway rule
 *            -> Payment.insert(...) -> receipt shown on screen
 */
public class PaymentController {
    /** Simulated cash option; this classroom application does not collect real money. */
    public static final String CASH_DEMO = "Cash (demo)";

    /** Payment methods come from the payment_method table (Admin > Dropdown Lists), not from Java code. */
    public Result<List<LookupItem>> loadMethods() {
        try { return Result.ok(LookupItem.findActive(LookupList.PAYMENT_METHOD), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /** Step 3-5: items the patient can pay (and those already paid, marked). */
    public Result<List<BillItem>> loadBillItems() {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        try { return Result.ok(Payment.findBillItems(SessionContext.userId()), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    public Result<List<Payment>> loadHistory() {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        try { return Result.ok(Payment.findByPatient(SessionContext.userId()), ""); }
        catch (SQLException exception) { return Result.fail(DbErrors.friendly(exception)); }
    }

    /**
     * Steps 6-9. Rules: the item must be one of the patient's unpaid items (cannot pay twice), a method must be chosen,
     * the wallet number must be a valid 03XXXXXXXXX number. DEMO gateway: a number ending in 0000 is declined
     * so the "payment failed" alternate scenario can be shown; the failed attempt is saved as FAILED.
     */
    public Result<Payment> payItem(String itemKey, long methodId, String walletText) {
        if (!SessionContext.hasRole(Role.PATIENT)) return Result.fail(SessionContext.NOT_ALLOWED);
        Map<String, String> errors = new LinkedHashMap<>();
        if (itemKey == null || itemKey.isEmpty()) errors.put("item", "Please select an appointment or lab test to pay for.");
        Validator.requireChoice(methodId, "method", "a payment method", errors);
        if (!errors.isEmpty()) return Result.invalid(errors);
        try {
            String method = LookupItem.findActiveName(LookupList.PAYMENT_METHOD, methodId);
            if (method == null) return Result.invalid(Map.of("method", "This payment method is no longer offered. Choose another one."));
            boolean cashDemo = CASH_DEMO.equals(method);
            String wallet = cashDemo ? null : Validator.requirePhone(walletText, "wallet", errors);
            if (!errors.isEmpty()) return Result.invalid(errors);
            BillItem item = null;
            for (BillItem candidate : Payment.findBillItems(SessionContext.userId())) {
                if (candidate.getKey().equals(itemKey)) item = candidate;
            }
            if (item == null) return Result.fail("This item is not yours or no longer exists.");
            if (item.isPaid()) return Result.fail("This item is already paid. A second payment is not allowed.");
            String masked = cashDemo ? null : wallet.substring(0, 4) + "*****" + wallet.substring(9);
            String receipt = "PULSE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            String reference = cashDemo ? "CASH-DEMO" : "DEMO-" + System.currentTimeMillis();
            boolean declined = !cashDemo && wallet.endsWith("0000");
            String status = declined ? "FAILED" : "SUCCESS";
            long id = Payment.insert(SessionContext.userId(), item, method, masked, reference, item.getAmount(), status, receipt);
            Payment saved = new Payment(id, item.getDescription(), method, item.getAmount(), status, receipt, "now");
            if (declined) return Result.fail("Payment failed. Please enter valid details and try again. (Demo: numbers ending in 0000 are declined.)");
            String message = cashDemo
                    ? "Cash payment recorded as successful (demo only; no money was collected). Receipt " + receipt + " for Rs. " + item.getAmount().toPlainString() + "."
                    : "Payment successful. Receipt " + receipt + " for Rs. " + item.getAmount().toPlainString() + ".";
            return Result.ok(saved, message);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) return Result.fail("This item is already paid. A second payment is not allowed.");
            return Result.fail(DbErrors.friendly(exception));
        }
    }
}
