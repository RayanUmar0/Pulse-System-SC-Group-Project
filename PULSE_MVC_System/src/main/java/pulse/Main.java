package pulse;

import javax.swing.SwingUtilities;
import pulse.common.db.DbErrors;
import pulse.common.db.MigrationRunner;
import pulse.common.model.StarterData;
import pulse.common.theme.Theme;
import pulse.common.view.MainFrame;

/**
 * PULSE entry point (started by ./run.sh).
 * 1. applies pending database migrations (never drops data)
 * 2. inserts starter data only into EMPTY tables
 * 3. installs the blue theme and opens the window (Sign in screen)
 */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            System.err.println("PULSE needs a desktop session to display its Swing screens.");
            return;
        }
        try {
            MigrationRunner.applyPending();
            StarterData.insertWhenEmpty();
        } catch (Exception exception) {
            DbErrors.log(exception);
            System.err.println("Database preparation failed; see logs/pulse.log. The Sign in screen will show database errors.");
        }
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame(AppScreens::forRole).setVisible(true);
        });
    }
}
