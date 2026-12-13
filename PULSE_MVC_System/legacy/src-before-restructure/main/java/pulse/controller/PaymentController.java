package pulse.controller;

import pulse.model.entity.Domain.BillableItem;
import pulse.model.entity.Domain.PaymentRecord;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;
import pulse.model.repository.BookingRepository;
import pulse.model.repository.PaymentRepository;
import pulse.validation.InputValidation;
import pulse.validation.ValidationException;

import java.sql.SQLException;
import java.util.List;

/** Validates payment demo fields and records the successful transaction through SQL. */
public final class PaymentController {
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    public PaymentController() { this(new BookingRepository(), new PaymentRepository()); }
    public PaymentController(BookingRepository bookings, PaymentRepository payments) { this.bookings=bookings; this.payments=payments; }

    public List<BillableItem> unpaidItems(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        return bookings.billableItems(user.id());
    }

    public List<PaymentRecord> history(UserAccount user) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        return payments.history(user.id());
    }

    public String pay(UserAccount user, String targetType, String targetIdInput, String methodInput,
                      String mobileInput, String referenceInput) throws SQLException, ValidationException {
        ControllerAccess.require(user, Role.PATIENT);
        String target = InputValidation.choice(targetType, "booking", "DOCTOR", "LAB");
        long targetId = InputValidation.id(targetIdInput, "booking");
        String method = InputValidation.choice(methodInput, "method", "Cash", "JazzCash Demo", "EasyPaisa Demo", "Bank Transfer Demo");
        String mobile = "";
        String reference = "";
        if (!"Cash".equals(method)) {
            mobile = InputValidation.phone(mobileInput, "mobile");
            reference = InputValidation.requiredText(referenceInput, "reference", 4, 30);
            if (!reference.matches("[A-Za-z0-9-]+")) throw new ValidationException("reference", "Use 4–30 letters, numbers or hyphens for the demo reference.");
        }
        BillableItem selected = null;
        for (BillableItem item : bookings.billableItems(user.id())) {
            if (item.targetType().equals(target) && item.targetId() == targetId) { selected=item; break; }
        }
        if (selected == null) throw new ValidationException("booking", "Select one of your unpaid confirmed bookings.");
        if (selected.amount().signum() <= 0) throw new ValidationException("booking", "No payment is due for this free booking.");
        return payments.recordSuccess(user.id(), selected, method, mobile, reference);
    }
}
