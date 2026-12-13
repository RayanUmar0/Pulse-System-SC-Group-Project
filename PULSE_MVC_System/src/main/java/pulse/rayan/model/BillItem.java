package pulse.rayan.model;

import java.math.BigDecimal;

/** Something a patient can pay for: an appointment fee or a lab test price. Use case: Make Payment (Rayan). */
public class BillItem {
    public static final String APPOINTMENT = "APPOINTMENT";
    public static final String LAB_TEST = "LAB_TEST";

    private final String type;
    private final long targetId;
    private final String description;
    private final BigDecimal amount;
    private final boolean paid;

    public BillItem(String type, long targetId, String description, BigDecimal amount, boolean paid) {
        this.type = type;
        this.targetId = targetId;
        this.description = description;
        this.amount = amount;
        this.paid = paid;
    }

    public String getType() { return type; }
    public long getTargetId() { return targetId; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public boolean isPaid() { return paid; }

    /** Unique key for the dropdown, e.g. "APPOINTMENT-12". */
    public String getKey() { return type + "-" + targetId; }
}
