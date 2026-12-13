package pulse.common.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import pulse.common.result.Result;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;

/**
 * Parent of every screen:
 *   page title + one-line explanation on top,
 *   white cards in the middle (each card exactly as tall as its content; the page scrolls),
 *   a status line at the bottom: blue for success, red for errors, grey while loading.
 * onShow() is called every time the screen is opened, so dropdowns reload fresh values from the database.
 */
public abstract class BasePanel extends JPanel {
    private final JPanel content = new WidthTrackingPanel();
    private final StatusBar status = new StatusBar();

    protected BasePanel(String title, String subtitle) {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.BACKGROUND);
        header.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_L, 28, Theme.SPACE_M, 28));
        header.add(UiFactory.pageTitle(title));
        header.add(Box.createVerticalStrut(Theme.SPACE_XS));
        header.add(UiFactory.label(subtitle, Theme.FONT_BODY, Theme.TEXT_MUTED));
        add(header, BorderLayout.NORTH);

        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(0, 28, Theme.SPACE_L, 28));
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        add(scroll, BorderLayout.CENTER);

        clearStatus();
        add(status, BorderLayout.SOUTH);
    }

    /** Adds a white card with a title; cards are stacked with a 16 px gap. */
    protected JPanel addCard(String title, JComponent body) { return addCard(title, null, body); }

    /** Adds a white card with a title and a short explanation under the title. */
    protected JPanel addCard(String title, String subtitle, JComponent body) {
        JPanel card = UiFactory.card(title, subtitle, body);
        addRow(card);
        return card;
    }

    /** Adds any component (a card, a row of cards) to the page. */
    protected void addRow(JComponent row) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (content.getComponentCount() > 0) content.add(Box.createVerticalStrut(Theme.SPACE_M));
        content.add(row);
    }

    /**
     * Puts components next to each other in one row, e.g. a form card (wider) and a summary card.
     * weights: share of the width of each component, e.g. 3, 2.
     */
    protected JPanel addSideBySide(JComponent[] parts, double... weights) {
        JPanel row = new JPanel(new GridBagLayout()) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        row.setOpaque(false);
        for (int i = 0; i < parts.length; i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = i;
            c.weightx = i < weights.length ? weights[i] : 1;
            c.fill = GridBagConstraints.BOTH;
            c.anchor = GridBagConstraints.NORTH;
            c.insets = new Insets(0, i == 0 ? 0 : Theme.SPACE_M, 0, 0);
            JComponent part = parts[i];
            JPanel holder = new JPanel(new BorderLayout()) {   // width comes from the weights, height from the part
                @Override public Dimension getPreferredSize() { return new Dimension(10, part.getPreferredSize().height); }
            };
            holder.setOpaque(false);
            holder.add(part, BorderLayout.NORTH);
            row.add(holder, c);
        }
        addRow(row);
        return row;
    }

    /** Called by the dashboard each time this screen is opened. Screens reload their lists here. */
    public void onShow() { }

    /** Called when another screen sends a record id here, e.g. Search Doctor -> Book Appointment. */
    public void receive(long id) { }

    public void showSuccess(String message) { setMessage(message, Kind.SUCCESS); }

    public void showError(String message) { setMessage(message, Kind.ERROR); }

    /** Neutral information (e.g. "You have signed out."). */
    public void showInfo(String message) { setMessage(message, Kind.INFO); }

    public void clearStatus() { setMessage(" ", Kind.INFO); }

    /** Success message in blue, failure in red, for any Controller Result. */
    public void showResult(Result<?> result) {
        if (result.isSuccess()) showSuccess(result.getMessage());
        else showError(result.getMessage());
    }

    /**
     * For IMPORTANT actions (save, book, pay, upload, cancel ...): the status line AND a popup.
     * Success -> blue popup with successTitle. Field mistakes -> one popup saying how many fields are red.
     * Any other failure (slot taken, payment declined, database down) -> red popup with the Controller's message.
     */
    public void showOutcome(Result<?> result, String successTitle) {
        showResult(result);
        if (result.isSuccess()) {
            Popup.success(this, successTitle, result.getMessage());
        } else if (!result.getFieldErrors().isEmpty()) {
            int count = result.getFieldErrors().size();
            Popup.error(this, "Please check the form", count == 1
                    ? "1 field needs your attention. It is marked in red with the reason underneath."
                    : count + " fields need your attention. They are marked in red with the reason underneath.");
        } else {
            Popup.error(this, "Could not complete", result.getMessage());
        }
    }

    /** UiTask calls this before a database call: shows "Loading..." and remembers the last message. */
    public void showLoading() {
        runningTasks++;
        status.show("Loading...", Kind.INFO);
    }

    /** UiTask calls this after the call: when nothing else is running, the last message comes back. */
    public void finishLoading() {
        runningTasks = Math.max(0, runningTasks - 1);
        if (runningTasks == 0) status.show(lastText, lastKind);
    }

    private int runningTasks = 0;
    private String lastText = " ";
    private Kind lastKind = Kind.INFO;

    private void setMessage(String message, Kind kind) {
        lastText = message == null || message.isBlank() ? " " : message;
        lastKind = kind;
        status.show(lastText, kind);
    }

    private enum Kind { SUCCESS, ERROR, INFO }

    /** The line at the bottom of every screen: a coloured dot and the message. */
    private static final class StatusBar extends JPanel {
        private final JLabel text = UiFactory.label(" ", Theme.FONT_BODY, Theme.TEXT);
        private Color dot = Theme.BORDER;

        StatusBar() {
            super(new BorderLayout());
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                    BorderFactory.createEmptyBorder(10, 46, 10, 28)));
            add(text);
        }

        void show(String message, Kind kind) {
            boolean empty = message == null || message.isBlank();
            text.setText(empty ? " " : message);
            switch (kind) {
                case SUCCESS -> { setBackground(Theme.SELECTED); text.setForeground(Theme.NAVY); dot = Theme.PRIMARY; }
                case ERROR -> { setBackground(Theme.ERROR_BG); text.setForeground(Theme.ERROR); dot = Theme.ERROR; }
                default -> { setBackground(Theme.SURFACE); text.setForeground(Theme.TEXT_MUTED); dot = empty ? Theme.SURFACE : Theme.BORDER; }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(dot);
            g.fillOval(28, getHeight() / 2 - 5, 10, 10);
            g.dispose();
        }
    }

    /** The page content follows the window width (no sideways scrolling); only up/down scrolls. */
    private static final class WidthTrackingPanel extends JPanel implements javax.swing.Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return r.height - 32; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
