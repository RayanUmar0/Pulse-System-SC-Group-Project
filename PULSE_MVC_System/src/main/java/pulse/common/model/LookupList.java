package pulse.common.model;

/**
 * The lookup tables an administrator (or a doctor typing a new value) can extend from the app.
 * Adding a value here needs NO Java change: it is a new row in the table.
 * Table and column names come only from these constants (never from user input), so the SQL stays safe.
 * usageSql counts how many records use one value (x = the lookup row), shown on the Dropdown Lists screen.
 */
public enum LookupList {
    SPECIALTY("specialty", "specialty_id", "specialty_name", "Specialty", 60,
            "(SELECT COUNT(*) FROM doctor_profile d WHERE d.specialty_id = x.specialty_id)"),
    TEST_CATEGORY("test_category", "category_id", "category_name", "Test category", 60,
            "(SELECT COUNT(*) FROM lab_test t WHERE t.category_id = x.category_id)"),
    PAYMENT_METHOD("payment_method", "method_id", "method_name", "Payment method", 20,
            "(SELECT COUNT(*) FROM payment p WHERE p.payment_method = x.method_name)");

    final String table;
    final String idColumn;
    final String nameColumn;
    final String usageSql;
    private final String label;
    private final int maxLength;

    LookupList(String table, String idColumn, String nameColumn, String label, int maxLength, String usageSql) {
        this.table = table;
        this.idColumn = idColumn;
        this.nameColumn = nameColumn;
        this.label = label;
        this.maxLength = maxLength;
        this.usageSql = usageSql;
    }

    public String label() { return label; }

    /** Longest name the column accepts (VARCHAR size), used by the Validator. */
    public int maxLength() { return maxLength; }

    @Override
    public String toString() { return label; }
}
