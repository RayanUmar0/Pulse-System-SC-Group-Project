package pulse.view;

import pulse.model.entity.Domain.UserAccount;

import java.awt.CardLayout;
import javax.swing.JFrame;
import javax.swing.JPanel;

/** Owns the single application window and switches between authentication and dashboard views. */
public final class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final AuthPanel authentication;
    private DashboardPanel dashboard;

    public MainFrame() {
        setTitle("PULSE | Health Information System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new java.awt.Dimension(1000, 640));
        setLocationRelativeTo(null);
        authentication = new AuthPanel(this);
        root.add(authentication,"auth");
        setContentPane(root);
        cards.show(root,"auth");
    }

    public void signedIn(UserAccount user) {
        if (dashboard != null) root.remove(dashboard);
        dashboard = new DashboardPanel(this,user);
        root.add(dashboard,"dashboard");
        cards.show(root,"dashboard");
        root.revalidate(); root.repaint();
    }

    public void signedOut() {
        if (dashboard != null) root.remove(dashboard);
        dashboard = null;
        authentication.clearPasswordFields();
        cards.show(root,"auth");
        root.revalidate(); root.repaint();
    }

    public void showPage(String pageId) { if (dashboard != null) dashboard.showPage(pageId); }
}
