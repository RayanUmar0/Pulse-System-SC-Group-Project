package pulse;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import pulse.view.MainFrame;
import pulse.view.Theme;

/** PULSE entry point. */
public final class Main {
    private Main() { }
    public static void main(String[] args) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            System.err.println("PULSE needs a desktop session to display its Swing screens.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); }
            catch (Exception ignored) { }
            Theme.configure();
            new MainFrame().setVisible(true);
        });
    }
}
