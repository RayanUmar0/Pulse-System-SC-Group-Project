package pulse.common.theme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.Locale;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

/**
 * Builds every styled component of PULSE from the Theme tokens, so all screens look the same.
 * A screen asks e.g. UiFactory.primaryButton("Save") or UiFactory.textField(100) instead of
 * creating and colouring a Swing component itself.
 */
public final class UiFactory {
    /** Client property set by FormGrid when a field has a validation error. */
    public static final String ERROR_FLAG = "pulse.error";
    /** Client property holding the maximum number of characters of a text input. */
    public static final String MAX_CHARS = "pulse.maxChars";

    private UiFactory() { }

    // =========================================================================================
    // buttons
    // =========================================================================================
    public enum ButtonKind { PRIMARY, SECONDARY, DANGER, GHOST }

    /** Main action of a card (only one per card): PRIMARY fill, white text. */
    public static JButton primaryButton(String text) { return new PulseButton(text, ButtonKind.PRIMARY); }

    /** Cancel / Clear / Refresh: white fill, PRIMARY border and text. */
    public static JButton secondaryButton(String text) { return new PulseButton(text, ButtonKind.SECONDARY); }

    /** Deactivate / Cancel appointment / Delete (always with a confirm dialog): white fill, red border and text. */
    public static JButton dangerButton(String text) { return new PulseButton(text, ButtonKind.DANGER); }

    /** A quiet text button (e.g. "Create an account" link). */
    public static JButton linkButton(String text) { return new PulseButton(text, ButtonKind.GHOST); }

    /** A button that paints its own rounded background so the colours are exact on every platform. */
    static final class PulseButton extends JButton {
        private final ButtonKind kind;

        PulseButton(String text, ButtonKind kind) {
            super(text);
            this.kind = kind;
            setFont(kind == ButtonKind.PRIMARY ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(0, Theme.BUTTON_PADDING_X, 0, Theme.BUTTON_PADDING_X));
            int min = kind == ButtonKind.GHOST ? 0 : Theme.BUTTON_MIN_WIDTH;
            int width = Math.max(min, getFontMetrics(getFont()).stringWidth(text) + 2 * Theme.BUTTON_PADDING_X);
            Dimension size = new Dimension(width, Theme.BUTTON_HEIGHT);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean pressed = getModel().isPressed();
            boolean hover = getModel().isRollover();
            Color fill;
            Color line;
            Color text;
            if (!isEnabled()) {
                fill = Theme.DISABLED_BG; line = Theme.DISABLED_BG; text = Theme.DISABLED_TEXT;
            } else if (kind == ButtonKind.PRIMARY) {
                fill = pressed ? Theme.PRIMARY_PRESSED : hover ? Theme.PRIMARY_HOVER : Theme.PRIMARY;
                line = fill; text = Theme.TEXT_ON_DARK;
            } else if (kind == ButtonKind.SECONDARY) {
                fill = pressed || hover ? Theme.PRIMARY_TINT : Theme.SURFACE; line = Theme.PRIMARY; text = Theme.PRIMARY;
            } else if (kind == ButtonKind.DANGER) {
                fill = pressed || hover ? Theme.ERROR_BG : Theme.SURFACE; line = Theme.ERROR; text = Theme.ERROR;
            } else {
                fill = pressed || hover ? Theme.PRIMARY_TINT : new Color(0, 0, 0, 0); line = fill; text = Theme.PRIMARY;
            }
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(line);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            setForeground(text);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    // =========================================================================================
    // inputs
    // =========================================================================================
    /** Text field for up to 100 characters (medium width). */
    public static JTextField textField() { return textField(100); }

    /**
     * Text field sized to what it holds: up to 15 characters -> small box (phone, fee, number),
     * otherwise a medium box. The user cannot type more than maxChars (same limit as the database column).
     */
    public static JTextField textField(int maxChars) {
        JTextField field = new JTextField();
        styleInput(field, maxChars <= 15 ? Theme.FIELD_SMALL : Theme.FIELD_MEDIUM);
        limit(field, maxChars);
        return field;
    }

    /** Password field: 8 to 64 characters (Validator), medium width. */
    public static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        styleInput(field, Theme.FIELD_MEDIUM);
        limit(field, 64);
        return field;
    }

    /** Multi-line text with a typing limit; FormGrid shows a "12 / 500" counter under it. */
    public static JTextArea textArea(int rows, int maxChars) {
        JTextArea area = new JTextArea(rows, 24);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.FONT_BODY);
        area.setForeground(Theme.TEXT);
        area.setBackground(Theme.SURFACE);
        area.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        limit(area, maxChars);
        return area;
    }

    /** Old call kept for screens that do not need a counter: 500 characters. */
    public static JTextArea textArea(int rows) { return textArea(rows, 500); }

    /** Stops typing or pasting beyond maxChars, so the text always fits its database column. */
    public static void limit(JTextComponent input, int maxChars) {
        input.putClientProperty(MAX_CHARS, maxChars);
        ((AbstractDocument) input.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
                    throws BadLocationException {
                replace(bypass, offset, 0, text, attributes);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int length, String text, AttributeSet attributes)
                    throws BadLocationException {
                String added = text == null ? "" : text;
                int room = maxChars - (bypass.getDocument().getLength() - length);
                if (room <= 0) return;
                bypass.replace(offset, length, added.length() > room ? added.substring(0, room) : added, attributes);
            }
        });
    }

    /** Applies font, colours, height, the default medium width and the focus/error border to any input. */
    public static void styleInput(JComponent input) { styleInput(input, Theme.INPUT_WIDTH); }

    /** Same as styleInput, with a chosen width (Theme.FIELD_SMALL or Theme.FIELD_MEDIUM). */
    public static void styleInput(JComponent input, int width) {
        input.setFont(Theme.FONT_BODY);
        input.setForeground(Theme.TEXT);
        input.setBackground(Theme.SURFACE);
        setWidth(input, width);
        updateBorder(input);
        input.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) { updateBorder(input); }
            @Override public void focusLost(FocusEvent event) { updateBorder(input); }
        });
    }

    /** Fixes the width of an input (height stays Theme.INPUT_HEIGHT). */
    public static void setWidth(JComponent input, int width) {
        Dimension size = new Dimension(width, Theme.INPUT_HEIGHT);
        input.setPreferredSize(size);
        input.setMinimumSize(new Dimension(Math.min(width, 120), Theme.INPUT_HEIGHT));
        input.setMaximumSize(size);
    }

    /** Picks the right border: error (1 px red), focused (2 px PRIMARY) or normal (1 px BORDER). */
    public static void updateBorder(JComponent input) {
        boolean error = Boolean.TRUE.equals(input.getClientProperty(ERROR_FLAG));
        Border line;
        if (error) line = BorderFactory.createLineBorder(Theme.ERROR, 1);
        else if (input.isFocusOwner()) line = BorderFactory.createLineBorder(Theme.PRIMARY, 2);
        else line = BorderFactory.createLineBorder(Theme.BORDER, 1);
        int inner = input.isFocusOwner() && !error ? 7 : 8;
        input.setBorder(BorderFactory.createCompoundBorder(line, BorderFactory.createEmptyBorder(2, inner, 2, inner)));
    }

    /** Radio button on a white card. */
    public static JRadioButton radio(String text) {
        JRadioButton radio = new JRadioButton(text);
        radio.setFont(Theme.FONT_BODY);
        radio.setForeground(Theme.TEXT);
        radio.setOpaque(false);
        radio.setFocusPainted(false);
        radio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return radio;
    }

    /** Check box on a white card. */
    public static JCheckBox checkBox(String text, boolean selected) {
        JCheckBox box = new JCheckBox(text, selected);
        box.setFont(Theme.FONT_BODY);
        box.setForeground(Theme.TEXT);
        box.setOpaque(false);
        box.setFocusPainted(false);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return box;
    }

    /** Puts radio buttons / check boxes next to each other on one line. */
    public static JPanel optionRow(JComponent... options) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        for (int i = 0; i < options.length; i++) {
            if (i > 0) row.add(Box.createHorizontalStrut(Theme.SPACE_M));
            row.add(options[i]);
        }
        return row;
    }

    // =========================================================================================
    // labels
    // =========================================================================================
    /** One title per screen: 24 bold NAVY. */
    public static JLabel pageTitle(String text) { return label(text, Theme.FONT_PAGE_TITLE, Theme.NAVY); }

    /** Card / section heading: 16 bold NAVY. */
    public static JLabel sectionTitle(String text) { return label(text, Theme.FONT_SECTION, Theme.NAVY); }

    /** Normal body label: 14 TEXT. */
    public static JLabel label(String text) { return label(text, Theme.FONT_BODY, Theme.TEXT); }

    /** Muted helper text: 12 TEXT_MUTED. */
    public static JLabel hint(String text) { return label(text, Theme.FONT_SMALL, Theme.TEXT_MUTED); }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** "DEMO PAYMENT (no real money is charged)" badge. */
    public static JLabel demoBadge(String text) {
        Pill badge = new Pill(text, Theme.PRIMARY_TINT, Theme.NAVY);
        badge.setFont(Theme.FONT_SMALL_BOLD);
        return badge;
    }

    // =========================================================================================
    // status pills (tables, badges)
    // =========================================================================================
    private static final Set<String> GOOD = Set.of("CONFIRMED", "COMPLETED", "SUCCESS", "ACTIVE", "AVAILABLE",
            "PAID", "PRESENT", "UPLOADED", "YES", "OPEN", "BOOKABLE");
    private static final Set<String> BAD = Set.of("CANCELLED", "FAILED", "INACTIVE", "ABSENT", "DECLINED", "NO", "CLOSED");
    private static final Set<String> WAITING = Set.of("BOOKED", "PENDING", "REFUNDED", "UNAVAILABLE", "INCOMPLETE",
            "NOT STARTED", "WAITING", "UNPAID", "HIDDEN");

    /** True when the text is one of the known status words, so tables draw it as a coloured pill. */
    public static boolean isStatus(String text) {
        String key = text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
        return GOOD.contains(key) || BAD.contains(key) || WAITING.contains(key);
    }

    /** {background, text} colours of a status pill: blue = good, red = problem, grey = waiting. */
    public static Color[] statusColors(String text) {
        String key = text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
        if (GOOD.contains(key)) return new Color[] { Theme.SELECTED, Theme.NAVY };
        if (BAD.contains(key)) return new Color[] { Theme.ERROR_BG, Theme.ERROR };
        return new Color[] { Theme.DISABLED_BG, Theme.TEXT_MUTED };
    }

    /** A rounded pill label, e.g. a status. */
    public static JLabel statusPill(String text) {
        Color[] colors = statusColors(text);
        return new Pill(text, colors[0], colors[1]);
    }

    /** JLabel that paints a rounded coloured background behind its text. */
    public static final class Pill extends JLabel {
        private Color fill;

        public Pill(String text, Color fill, Color textColor) {
            super(text);
            this.fill = fill;
            setFont(Theme.FONT_SMALL_BOLD);
            setForeground(textColor);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        }

        public void setColors(Color fill, Color text) { this.fill = fill; setForeground(text); repaint(); }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** A filled circle with one or two letters in it (avatar, stat icon). */
    public static JComponent circleBadge(String letters, Color fill, Color text, int size) {
        JComponent circle = new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(fill);
                g.fillOval(0, 0, size - 1, size - 1);
                g.setColor(text);
                g.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, Math.max(11, size / 3)));
                int w = g.getFontMetrics().stringWidth(letters);
                int h = g.getFontMetrics().getAscent();
                g.drawString(letters, (size - w) / 2, (size + h) / 2 - 2);
                g.dispose();
            }
        };
        Dimension d = new Dimension(size, size);
        circle.setPreferredSize(d);
        circle.setMinimumSize(d);
        circle.setMaximumSize(d);
        return circle;
    }

    /** "Ayesha Khan" -> "AK". */
    public static String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase(Locale.ROOT);
    }

    // =========================================================================================
    // containers
    // =========================================================================================
    /** White card with rounded corners, a title and the body. */
    public static JPanel card(String title, JComponent body) { return card(title, null, body); }

    /** White card with a title, a one-line explanation under it, and the body. */
    public static JPanel card(String title, String subtitle, JComponent body) {
        Card card = new Card();
        card.setLayout(new BorderLayout(0, Theme.SPACE_M));
        if (title != null) {
            JPanel head = new JPanel();
            head.setOpaque(false);
            head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
            JLabel t = sectionTitle(title);
            t.setAlignmentX(Component.LEFT_ALIGNMENT);
            head.add(t);
            if (subtitle != null && !subtitle.isBlank()) {
                head.add(Box.createVerticalStrut(2));
                JLabel s = hint(subtitle);
                s.setAlignmentX(Component.LEFT_ALIGNMENT);
                head.add(s);
            }
            card.add(head, BorderLayout.NORTH);
        }
        body.setOpaque(false);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /**
     * A rounded white panel. Its maximum height is its preferred height, so a card is exactly as tall
     * as its content and never stretches into an empty box.
     */
    public static class Card extends JPanel {
        private Color fill = Theme.SURFACE;

        public Card() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        public void setFill(Color fill) { this.fill = fill; repaint(); }

        @Override
        public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(20, 66, 94, 14));                       // soft shadow
            g.fillRoundRect(1, 3, getWidth() - 2, getHeight() - 3, Theme.RADIUS + 2, Theme.RADIUS + 2);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 3, Theme.RADIUS, Theme.RADIUS);
            g.setColor(Theme.BORDER);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 3, Theme.RADIUS, Theme.RADIUS);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** A left-aligned row of buttons with 8 px gaps. */
    public static JPanel buttonRow(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        for (int i = 0; i < buttons.length; i++) {
            if (i > 0) row.add(Box.createHorizontalStrut(Theme.SPACE_S));
            row.add(buttons[i]);
        }
        return row;
    }

    // =========================================================================================
    // tables
    // =========================================================================================
    /** Styles a table: 36 px rows, light header with NAVY bold text, no grid lines, status words as pills. */
    public static void styleTable(JTable table) {
        table.setFont(Theme.FONT_BODY);
        table.setForeground(Theme.TEXT);
        table.setBackground(Theme.SURFACE);
        table.setRowHeight(Theme.TABLE_ROW_HEIGHT);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.SELECTED);
        table.setSelectionForeground(Theme.TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                JLabel cell = (JLabel) super.getTableCellRendererComponent(t, value, false, false, row, column);
                cell.setOpaque(true);
                cell.setBackground(Theme.PRIMARY_TINT);
                cell.setForeground(Theme.NAVY);
                cell.setFont(Theme.FONT_SMALL_BOLD);
                cell.setText(value == null ? "" : value.toString().toUpperCase(Locale.ROOT));
                cell.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                return cell;
            }
        });
        header.setPreferredSize(new Dimension(10, 34));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private final Pill pill = new Pill("", Theme.SELECTED, Theme.NAVY);
            private final JPanel pillHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
            { pillHolder.add(pill); }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                Color background = selected ? Theme.SELECTED : row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT;
                String text = value == null ? "" : value.toString();
                if (isStatus(text)) {
                    Color[] colors = statusColors(text);
                    pill.setText(text);
                    pill.setColors(colors[0], colors[1]);
                    pillHolder.setBackground(background);
                    return pillHolder;
                }
                JLabel cell = (JLabel) super.getTableCellRendererComponent(t, value, selected, false, row, column);
                cell.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DISABLED_BG),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                cell.setBackground(background);
                cell.setForeground(Theme.TEXT);
                cell.setToolTipText(text.length() > 30 ? text : null);
                return cell;
            }
        });
    }
}
