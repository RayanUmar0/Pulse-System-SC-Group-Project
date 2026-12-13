package pulse.common.session;

/** The four roles stored in user_account.role. The role always comes from the database, never from the login form. */
public enum Role {
    PATIENT("Patient"),
    DOCTOR("Doctor"),
    LAB_TECHNICIAN("Lab Technician"),
    ADMIN("Administrator");

    private final String label;

    Role(String label) { this.label = label; }

    /** Text shown on screen, e.g. "Lab Technician". */
    public String label() { return label; }

    @Override
    public String toString() { return label; }
}
