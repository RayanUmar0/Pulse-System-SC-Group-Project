package pulse.common.home.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pulse.common.home.controller.HomeController;
import pulse.common.session.SessionContext;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;
import pulse.common.view.BasePanel;
import pulse.common.view.Navigator;
import pulse.common.view.ScreenEntry;
import pulse.common.view.UiTask;

/**
 * Home dashboard for every role:
 *   1. greeting banner with the role's main action,
 *   2. summary cards with REAL counts (click a card to open its screen),
 *   3. "Up next" (the next appointments / tests / account changes) and "Quick actions" side by side.
 * Call path: onShow() -> HomeController.loadCards() and loadAgenda() -> Dashboard.count / agenda (SQL)
 */
public class HomePanel extends BasePanel {
    private final HomeController controller = new HomeController();
    private final List<ScreenEntry> actions = new ArrayList<>();
    private final JLabel greeting = UiFactory.label("Welcome", Theme.FONT_HERO, Theme.TEXT_ON_DARK);
    private final JPanel statsRow = new JPanel(new GridLayout(1, 0, Theme.SPACE_M, 0)) {
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    };
    private final JPanel agenda = new JPanel();

    public HomePanel(List<ScreenEntry> roleScreens) {
        super("Home", "Your PULSE summary. Every number comes straight from the database.");
        for (ScreenEntry entry : roleScreens) if (!entry.getKey().equals("home")) actions.add(entry);

        addRow(banner());
        statsRow.setOpaque(false);
        addRow(statsRow);

        agenda.setOpaque(false);
        agenda.setLayout(new BoxLayout(agenda, BoxLayout.Y_AXIS));
        JPanel tiles = new JPanel(new GridLayout(0, 2, Theme.SPACE_S, Theme.SPACE_S));
        tiles.setOpaque(false);
        for (ScreenEntry entry : actions) if (!entry.getKey().equals("account")) tiles.add(tile(entry));
        addSideBySide(new JComponent[] {
                UiFactory.card("Up next", "What needs your attention", agenda),
                UiFactory.card("Quick actions", "Everything your role can do", tiles) }, 1, 1);
    }

    @Override
    public void onShow() {
        if (SessionContext.currentUser() != null) {
            String name = SessionContext.currentUser().getFullName().split("\\s+")[0];
            int hour = LocalTime.now().getHour();
            String part = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
            greeting.setText(part + ", " + name);
        }
        UiTask.run(this, controller::loadCards, result -> {
            statsRow.removeAll();
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            List<String[]> cards = result.getData();
            statsRow.setLayout(new GridLayout(0, cards.size() > 4 ? 3 : Math.max(1, cards.size()), Theme.SPACE_M, Theme.SPACE_M));
            for (String[] card : cards) statsRow.add(statCard(card));
            statsRow.revalidate();
            statsRow.repaint();
            showSuccess("Dashboard updated with the latest numbers.");
        });
        UiTask.run(this, controller::loadAgenda, result -> {
            agenda.removeAll();
            if (!result.isSuccess()) { showError(result.getMessage()); return; }
            if (result.getData().isEmpty()) {
                JLabel none = UiFactory.label("<html>Nothing waiting right now.<br>Use a quick action to get started.</html>",
                        Theme.FONT_BODY, Theme.TEXT_MUTED);
                agenda.add(none);
            }
            for (String[] row : result.getData()) agenda.add(agendaRow(row));
            agenda.revalidate();
            agenda.repaint();
        });
    }

    /** Navy-to-blue banner: greeting, role and the role's most used action. */
    private JComponent banner() {
        JPanel banner = new JPanel(new BorderLayout()) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setPaint(new GradientPaint(0, 0, Theme.NAVY, getWidth(), 0, Theme.PRIMARY));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS);
                g.setColor(new Color(255, 255, 255, 22));
                g.fillOval(getWidth() - 180, -60, 240, 240);
                g.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(greeting);
        words.add(Box.createVerticalStrut(6));
        String role = SessionContext.currentUser() == null ? "" : SessionContext.currentUser().getRole().label();
        words.add(UiFactory.label("Signed in as " + role + ". Here is what is happening today.", Theme.FONT_BODY, Theme.SELECTED));
        banner.add(words, BorderLayout.CENTER);
        if (!actions.isEmpty()) {
            ScreenEntry main = actions.get(0);
            JButton go = UiFactory.secondaryButton(main.getMenuText());
            go.addActionListener(event -> Navigator.open(main.getKey(), 0));
            JPanel right = new JPanel(new java.awt.GridBagLayout());
            right.setOpaque(false);
            right.add(go);
            banner.add(right, BorderLayout.EAST);
        }
        return banner;
    }

    /** One summary card: icon circle, big number, title and explanation. Clicking opens the related screen. */
    private JComponent statCard(String[] card) {
        JPanel top = new JPanel(new BorderLayout());          // big number on the left, small badge on the right
        top.setOpaque(false);
        top.add(UiFactory.label(card[1], Theme.FONT_STAT, Theme.NAVY), BorderLayout.WEST);
        top.add(UiFactory.circleBadge(UiFactory.initials(card[0]), Theme.PRIMARY_TINT, Theme.PRIMARY, 36), BorderLayout.EAST);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        for (JComponent part : new JComponent[] { top,
                UiFactory.label(card[0], Theme.FONT_BODY_BOLD, Theme.TEXT), UiFactory.hint(card[2]) }) {
            part.setAlignmentX(LEFT_ALIGNMENT);
            body.add(part);
        }
        JPanel panel = UiFactory.card(null, body);
        panel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        panel.setToolTipText("Open " + card[0].toLowerCase());
        panel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) { Navigator.open(card[3], 0); }
        });
        return panel;
    }

    /** One "Up next" line: date/time on the left, what and with whom, status pill on the right. */
    private JComponent agendaRow(String[] row) {
        JPanel line = new JPanel(new BorderLayout(Theme.SPACE_M, 0));
        line.setOpaque(false);
        line.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DISABLED_BG),
                BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        JLabel when = UiFactory.label(row[0], Theme.FONT_SMALL_BOLD, Theme.PRIMARY);
        when.setPreferredSize(new Dimension(120, 20));
        line.add(when, BorderLayout.WEST);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(UiFactory.label(row[1], Theme.FONT_BODY_BOLD, Theme.TEXT));
        words.add(UiFactory.hint(row[2]));
        line.add(words, BorderLayout.CENTER);
        JPanel pill = new JPanel(new java.awt.GridBagLayout());
        pill.setOpaque(false);
        pill.add(UiFactory.statusPill(row[3]));
        line.add(pill, BorderLayout.EAST);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return line;
    }

    /** A clickable tile for one use case: name and a one-line description. */
    private JComponent tile(ScreenEntry entry) {
        UiFactory.Card tile = new UiFactory.Card();
        tile.setFill(Theme.BACKGROUND);
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        tile.setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));
        tile.add(UiFactory.label(entry.getMenuText(), Theme.FONT_BODY_BOLD, Theme.NAVY));
        tile.add(Box.createVerticalStrut(2));
        tile.add(UiFactory.hint(entry.getDescription()));
        tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tile.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) { Navigator.open(entry.getKey(), 0); }
            @Override public void mouseEntered(MouseEvent event) { tile.setFill(Theme.PRIMARY_TINT); }
            @Override public void mouseExited(MouseEvent event) { tile.setFill(Theme.BACKGROUND); }
        });
        return tile;
    }
}
