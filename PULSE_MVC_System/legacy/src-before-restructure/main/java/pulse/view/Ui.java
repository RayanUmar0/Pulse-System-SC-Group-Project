package pulse.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Shared Swing layout helpers; feature views keep their forms compact and consistent. */
public final class Ui {
    private Ui() { }

    public static JPanel page(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setBackground(Theme.PAGE);
        page.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel heading = new JPanel(new BorderLayout(0, 4));
        heading.setOpaque(false);
        JLabel headingLabel = new JLabel(title);
        headingLabel.setFont(Theme.TITLE);
        headingLabel.setForeground(Theme.NAVY);
        JLabel help = new JLabel(subtitle);
        help.setForeground(Theme.MUTED);
        heading.add(headingLabel, BorderLayout.NORTH);
        heading.add(help, BorderLayout.CENTER);
        page.add(heading, BorderLayout.NORTH);
        return page;
    }

    public static JPanel card(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Theme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        if (title != null && !title.isBlank()) {
            JLabel label = new JLabel(title);
            label.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 16));
            label.setForeground(Theme.BLUE);
            card.add(label, BorderLayout.NORTH);
        }
        return card;
    }

    public static JPanel grid() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        return panel;
    }

    public static void row(JPanel panel, int row, String caption, Component component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(3, 0, 3, 10);
        JLabel label = new JLabel(caption);
        label.setFont(Theme.LABEL);
        label.setForeground(Theme.TEXT);
        panel.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(3, 0, 3, 0);
        panel.add(component, c);
    }

    public static JTextField field(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(Theme.BODY);
        Dimension size = new Dimension(inputWidth(field, columns), Theme.INPUT_HEIGHT);
        field.setPreferredSize(size);
        field.setMaximumSize(size);
        return field;
    }

    public static JPasswordField password(int columns) {
        JPasswordField field = new JPasswordField(columns);
        field.setFont(Theme.BODY);
        Dimension size = new Dimension(inputWidth(field, columns), Theme.INPUT_HEIGHT);
        field.setPreferredSize(size);
        field.setMaximumSize(size);
        return field;
    }

    public static JTextArea area(int rows, int columns) {
        JTextArea area = new JTextArea(rows, columns);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.BODY);
        area.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        area.setPreferredSize(new Dimension(Theme.TEXT_AREA_WIDTH, Math.max(58, rows * 23 + 12)));
        return area;
    }

    @SafeVarargs
    public static <T> JComboBox<T> combo(T... values) {
        JComboBox<T> box = new JComboBox<>(values);
        box.setFont(Theme.BODY);
        Dimension size = new Dimension(250, Theme.INPUT_HEIGHT);
        box.setPreferredSize(size);
        box.setMaximumSize(new Dimension(Theme.INPUT_MAX_WIDTH, Theme.INPUT_HEIGHT));
        return box;
    }

    private static int inputWidth(JTextField field, int columns) {
        int characterWidth = field.getFontMetrics(Theme.BODY).charWidth('0');
        return Math.max(Theme.INPUT_MIN_WIDTH,
                Math.min(Theme.INPUT_MAX_WIDTH, columns * characterWidth + 24));
    }

    public static JButton primary(String text) { return button(text, true); }
    public static JButton secondary(String text) { return button(text, false); }

    private static JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        button.setFont(Theme.LABEL);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 13, 8, 13));
        button.setBackground(primary ? Theme.BLUE : Theme.BLUE_LIGHT);
        button.setForeground(primary ? Theme.WHITE : Theme.NAVY);
        return button;
    }

    public static JPanel actions(Component... controls) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panel.setOpaque(false);
        for (Component component : controls) panel.add(component);
        return panel;
    }

    public static JLabel status() {
        JLabel label = new JLabel(" ");
        label.setFont(Theme.BODY);
        label.setForeground(Theme.MUTED);
        return label;
    }

    public static void message(JLabel label, String text, boolean error) {
        label.setText(text == null || text.isBlank() ? " " : text);
        label.setForeground(error ? Theme.ERROR : Theme.SUCCESS);
    }

    public static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setGridColor(Theme.BORDER);
        return table;
    }

    public static JScrollPane scroll(Component component, int height) {
        JScrollPane pane = new JScrollPane(component);
        pane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        pane.setPreferredSize(new Dimension(760, height));
        return pane;
    }

    public static JPanel titledContent(String title, Component content) {
        JPanel card = card(title);
        card.add(content, BorderLayout.CENTER);
        return card;
    }
}
