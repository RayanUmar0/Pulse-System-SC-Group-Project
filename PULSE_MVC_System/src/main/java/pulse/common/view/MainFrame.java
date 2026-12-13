package pulse.common.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pulse.common.auth.controller.AuthController;
import pulse.common.auth.view.AuthScreen;
import pulse.common.model.User;
import pulse.common.session.Role;
import pulse.common.theme.PulseLogo;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;

/**
 * The application window. It shows either the Sign in screen or the dashboard:
 *   sidebar (navy): PULSE logo, the menu of the signed-in role only, the active item highlighted
 *   top bar (white): where you are (role / screen), today's date, the user's initials, name, role, Sign out
 *   content: the selected screen
 * Which screens each role gets is decided in pulse.AppScreens.
 */
public class MainFrame extends JFrame implements Navigator.Target {
    private final Function<Role, List<ScreenEntry>> menuForRole;
    private final CardLayout windowCards = new CardLayout();
    private final JPanel window = new JPanel(windowCards);
    private final AuthScreen authScreen;
    private final AuthController authController = new AuthController();

    private final CardLayout contentCards = new CardLayout();
    private final JPanel content = new JPanel(contentCards);
    private final JPanel menu = new JPanel();
    private final JLabel breadcrumb = UiFactory.label("", Theme.FONT_BODY, Theme.TEXT_MUTED);
    private final JLabel userName = UiFactory.label("", Theme.FONT_BODY_BOLD, Theme.TEXT);
    private final JLabel userRole = UiFactory.label("", Theme.FONT_SMALL, Theme.TEXT_MUTED);
    private final JPanel avatarHolder = new JPanel(new BorderLayout());
    private final Map<String, ScreenEntry> entries = new LinkedHashMap<>();
    private final Map<String, BasePanel> createdScreens = new HashMap<>();
    private final Map<String, MenuItem> menuItems = new HashMap<>();
    private Role currentRole;

    public MainFrame(Function<Role, List<ScreenEntry>> menuForRole) {
        super("PULSE - Health Information and Appointment System");
        this.menuForRole = menuForRole;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 700));
        setSize(1366, 768);
        setLocationRelativeTo(null);

        authScreen = new AuthScreen(this::showDashboard);
        window.add(authScreen, "auth");
        window.add(buildDashboard(), "dashboard");
        setContentPane(window);
        Navigator.register(this);
        showSignIn("");
    }

    /** Shows the Sign in screen (start-up and after Sign out). */
    public void showSignIn(String message) {
        authScreen.reset(message);
        windowCards.show(window, "auth");
    }

    /** Called by the Sign in screen after AuthController.signIn succeeded. Builds the role's menu. */
    public void showDashboard(User user) {
        currentRole = user.getRole();
        userName.setText(user.getFullName());
        userRole.setText(user.getRole().label());
        avatarHolder.removeAll();
        avatarHolder.add(UiFactory.circleBadge(UiFactory.initials(user.getFullName()), Theme.PRIMARY, Theme.TEXT_ON_DARK, 38));
        entries.clear();
        createdScreens.clear();
        menuItems.clear();
        content.removeAll();
        menu.removeAll();

        menu.add(sectionLabel("MENU"));
        boolean accountShown = false;
        for (ScreenEntry entry : menuForRole.apply(user.getRole())) {
            if (entry.getKey().equals("account") && !accountShown) {
                menu.add(Box.createVerticalStrut(Theme.SPACE_S));
                menu.add(sectionLabel("ACCOUNT"));
                accountShown = true;
            }
            entries.put(entry.getKey(), entry);
            MenuItem item = new MenuItem(entry);
            menuItems.put(entry.getKey(), item);
            menu.add(item);
        }
        menu.add(Box.createVerticalGlue());
        windowCards.show(window, "dashboard");
        openScreen("home", 0);
        menu.revalidate();
        menu.repaint();
    }

    /** Opens a screen by key (sidebar click or Navigator.open). Creates it once, then reuses it. */
    @Override
    public void openScreen(String key, long id) {
        ScreenEntry entry = entries.get(key);
        if (entry == null) return;
        UiTask.run(null, authController::refreshSession, result -> {
            if (!result.isSuccess()) { showSignIn(result.getMessage()); return; }
            BasePanel screen = createdScreens.get(key);
            if (screen == null) {
                screen = entry.create();
                createdScreens.put(key, screen);
                content.add(screen, key);
            }
            for (Map.Entry<String, MenuItem> item : menuItems.entrySet()) {
                item.getValue().setActive(item.getKey().equals(key));
            }
            breadcrumb.setText("<html>" + currentRole.label() + " &nbsp;/&nbsp; <b><font color='#14425E'>"
                    + entry.getMenuText() + "</font></b></html>");
            contentCards.show(content, key);
            screen.onShow();
            if (id > 0) screen.receive(id);
        });
    }

    private JPanel buildDashboard() {
        JPanel dashboard = new JPanel(new BorderLayout());
        dashboard.add(buildSidebar(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.add(buildTopBar(), BorderLayout.NORTH);
        content.setBackground(Theme.BACKGROUND);
        right.add(content, BorderLayout.CENTER);
        dashboard.add(right, BorderLayout.CENTER);
        return dashboard;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.NAVY);
        sidebar.setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 10));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setBackground(Theme.NAVY_DARK);
        brand.setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, Theme.HEADER_HEIGHT));
        brand.setBorder(BorderFactory.createEmptyBorder(14, 8, 0, 0));
        brand.add(new PulseLogo(36));
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(UiFactory.label("PULSE", new java.awt.Font(Theme.FONT_FAMILY, java.awt.Font.BOLD, 20), Theme.TEXT_ON_DARK));
        words.add(UiFactory.label("Health & Appointments", Theme.FONT_SMALL, Theme.SIDEBAR_TEXT));
        brand.add(words);
        sidebar.add(brand, BorderLayout.NORTH);

        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setOpaque(false);
        menu.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_M, 12, Theme.SPACE_M, 12));
        sidebar.add(menu, BorderLayout.CENTER);

        JLabel footer = UiFactory.label("<html>Semester project<br>Huzaifa &middot; Mujeeb &middot; Rayan</html>",
                Theme.FONT_SMALL, Theme.SIDEBAR_TEXT);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 24, Theme.SPACE_M, 0));
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setPreferredSize(new Dimension(10, Theme.HEADER_HEIGHT));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 28, 0, 20)));
        bar.add(breadcrumb, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        right.setOpaque(false);
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH));
        JLabel date = UiFactory.label(today, Theme.FONT_SMALL, Theme.TEXT_MUTED);
        date.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 20));
        right.add(date);
        avatarHolder.setOpaque(false);
        right.add(avatarHolder);
        JPanel who = new JPanel();
        who.setOpaque(false);
        who.setLayout(new BoxLayout(who, BoxLayout.Y_AXIS));
        who.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 18));
        who.add(userName);
        who.add(userRole);
        right.add(who);
        JButton signOut = UiFactory.secondaryButton("Sign out");
        signOut.addActionListener(event -> {
            authController.signOut();
            showSignIn("You have signed out.");
        });
        right.add(signOut);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private static JLabel sectionLabel(String text) {
        JLabel label = UiFactory.label(text, Theme.FONT_SMALL_BOLD, Theme.SIDEBAR_TEXT);
        label.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_S, 12, Theme.SPACE_S, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    /** One sidebar item: rounded light-blue pill when active, darker blue under the mouse. */
    private final class MenuItem extends JComponent {
        private final ScreenEntry entry;
        private boolean active;
        private boolean hover;

        MenuItem(ScreenEntry entry) {
            this.entry = entry;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            Dimension size = new Dimension(Theme.SIDEBAR_WIDTH - 24, 40);
            setPreferredSize(size);
            setMaximumSize(size);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(entry.getDescription() + "  (use case owner: " + entry.getOwner() + ")");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent event) { openScreen(entry.getKey(), 0); }
                @Override public void mouseEntered(MouseEvent event) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent event) { hover = false; repaint(); }
            });
        }

        void setActive(boolean active) { this.active = active; repaint(); }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (active || hover) {
                g.setColor(active ? Theme.SELECTED : Theme.SIDEBAR_HOVER);
                g.fillRoundRect(0, 2, getWidth(), getHeight() - 4, 10, 10);
            }
            Color dot = active ? Theme.PRIMARY : Theme.SIDEBAR_TEXT;
            g.setColor(dot);
            g.fillOval(14, getHeight() / 2 - 3, 6, 6);
            g.setFont(active ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
            g.setColor(active ? Theme.NAVY : Theme.TEXT_ON_DARK);
            int baseline = (getHeight() + g.getFontMetrics().getAscent()) / 2 - 2;
            g.drawString(entry.getMenuText(), 30, baseline);
            g.dispose();
        }
    }
}
