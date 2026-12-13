package pulse.common.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;

/**
 * The PULSE popup: one themed dialog for every important moment, instead of the plain grey JOptionPane.
 *   Popup.success(this, "Appointment booked", "Appointment #12 confirmed ...")   -> blue tick, OK button
 *   Popup.error(this, "Payment failed", "Please enter valid details ...")        -> red mark, OK button
 *   if (!Popup.confirm(this, "Cancel appointment?", "The slot will be released.", "Yes, cancel", true)) return;
 * Enter presses the main button, Escape closes. The popup is modal: the screen waits until it is closed.
 */
public final class Popup {

    private enum Kind { SUCCESS, ERROR, QUESTION, DANGER }

    private Popup() { }

    /** Something important worked (saved, booked, paid, uploaded). */
    public static void success(Component parent, String title, String message) {
        show(parent, Kind.SUCCESS, title, message, "OK", null);
    }

    /** Something important could not be done. */
    public static void error(Component parent, String title, String message) {
        show(parent, Kind.ERROR, title, message, "OK", null);
    }

    /**
     * Asks before an important step. danger = true for steps that remove or cancel something (red button).
     * Returns true only when the user clicks the confirm button.
     */
    public static boolean confirm(Component parent, String title, String message, String confirmText, boolean danger) {
        return show(parent, danger ? Kind.DANGER : Kind.QUESTION, title, message, confirmText, "Go back");
    }

    private static boolean show(Component parent, Kind kind, String title, String message, String mainText, String otherText) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        boolean[] confirmed = { false };

        JPanel body = new JPanel(new BorderLayout(Theme.SPACE_L, 0));
        body.setBackground(Theme.SURFACE);
        body.setBorder(BorderFactory.createEmptyBorder(26, 26, 20, 26));
        body.add(new Icon(kind), BorderLayout.WEST);

        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel heading = UiFactory.label(title, Theme.FONT_SECTION, kind == Kind.ERROR || kind == Kind.DANGER ? Theme.ERROR : Theme.NAVY);
        JLabel text = UiFactory.label("<html><div style='width:300px'>" + escape(message) + "</div></html>", Theme.FONT_BODY, Theme.TEXT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        words.add(heading);
        words.add(Box.createVerticalStrut(Theme.SPACE_S));
        words.add(text);
        body.add(words, BorderLayout.CENTER);

        JButton main = kind == Kind.DANGER ? UiFactory.dangerButton(mainText) : UiFactory.primaryButton(mainText);
        main.addActionListener(event -> { confirmed[0] = true; dialog.dispose(); });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_S, 0));
        buttons.setBackground(Theme.BACKGROUND);
        buttons.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        if (otherText != null) {
            JButton other = UiFactory.secondaryButton(otherText);
            other.addActionListener(event -> dialog.dispose());
            buttons.add(other);
        }
        buttons.add(main);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.SURFACE);
        root.add(body, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        root.registerKeyboardAction(event -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(main);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);          // waits here until the user closes the popup
        return confirmed[0];
    }

    /** Messages come from the Controller; make sure a "<" in a typed name cannot break the HTML. */
    private static String escape(String message) {
        String text = message == null ? "" : message;
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    /** A painted circle: blue tick (success), red "!" (error / danger), blue "?" (question). */
    private static final class Icon extends JComponent {
        private final Kind kind;

        Icon(Kind kind) {
            this.kind = kind;
            setPreferredSize(new Dimension(48, 48));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean bad = kind == Kind.ERROR || kind == Kind.DANGER;
            g.setColor(bad ? Theme.ERROR_BG : Theme.SELECTED);
            g.fillOval(0, 0, 48, 48);
            Color mark = bad ? Theme.ERROR : Theme.PRIMARY;
            g.setColor(mark);
            g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (kind == Kind.SUCCESS) {
                g.drawPolyline(new int[] { 14, 21, 34 }, new int[] { 25, 32, 17 }, 3);
            } else if (bad) {
                g.drawLine(24, 13, 24, 28);
                g.fillOval(21, 33, 6, 6);
            } else {
                g.setFont(Theme.FONT_STAT.deriveFont(26f));
                g.drawString("?", 17, 34);
            }
            g.dispose();
        }
    }
}
