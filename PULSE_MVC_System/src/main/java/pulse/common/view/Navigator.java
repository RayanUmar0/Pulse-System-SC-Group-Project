package pulse.common.view;

/**
 * Lets one screen open another without knowing its class (so a member's folder never imports
 * another member's view). The dashboard (MainFrame) registers itself here.
 * Example: SearchDoctorPanel -> Navigator.open("book-appointment", doctorId).
 */
public final class Navigator {
    /** Implemented by the dashboard. */
    public interface Target {
        void openScreen(String key, long id);
    }

    private static Target target;

    private Navigator() { }

    public static void register(Target dashboard) { target = dashboard; }

    /** Opens the screen with this key and passes the id to its receive(id) method (0 = nothing). */
    public static void open(String key, long id) {
        if (target != null) target.openScreen(key, id);
    }
}
