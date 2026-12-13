package pulse.common.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;

/**
 * A form laid out in columns (2 by default). Every field is one block:
 *     Label *            (red * = required)
 *     [ input ]          (input keeps its own width: small for phone/fee, medium for names)
 *     hint or error      (turns red with the Controller's message when validation fails)
 * Multi-line text areas take the full width of the form and show a "12 / 500" character counter.
 *
 * Views use:   form.addField("email", "Email", true, emailField, "e.g. ali@example.com")
 * and after a Controller call:   form.showErrors(result.getFieldErrors())
 */
public class FormGrid extends JPanel {
    private final int columns;
    private final int columnWidth;
    private final Map<String, JComponent> inputs = new LinkedHashMap<>();
    private final Map<String, JLabel> messages = new LinkedHashMap<>();
    private final Map<String, String> hints = new LinkedHashMap<>();
    private int column = 0;
    private int row = 0;

    public FormGrid() { this(2); }

    /** columns = how many fields sit next to each other. */
    public FormGrid(int columns) { this(columns, Theme.FORM_COLUMN); }

    /** Narrower columns for search filters, e.g. new FormGrid(4, 230): a field never gets wider than its column. */
    public FormGrid(int columns, int columnWidth) {
        super(new GridBagLayout());
        this.columns = columns;
        this.columnWidth = columnWidth;
        setOpaque(false);
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = columns;
        filler.gridy = 0;
        filler.weightx = 1;
        add(Box.createHorizontalGlue(), filler);       // keeps the fields on the left
    }

    /** Adds one labelled field. key = the field name used in Result.fieldErrors. */
    public void addField(String key, String labelText, boolean required, JComponent input, String hint) {
        addField(key, labelText, required, input, hint, input instanceof JTextArea);
    }

    /** Same as addField, but the field always uses the whole width of the form. */
    public void addWideField(String key, String labelText, boolean required, JComponent input, String hint) {
        addField(key, labelText, required, input, hint, true);
    }

    private void addField(String key, String labelText, boolean required, JComponent input, String hint, boolean wide) {
        JPanel block = new JPanel();
        block.setOpaque(false);
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));

        JLabel label = UiFactory.label(required ? "<html>" + labelText + " <font color='#B3261E'>*</font></html>" : labelText,
                Theme.FONT_LABEL, Theme.TEXT);
        block.add(leftAligned(label));
        block.add(Box.createVerticalStrut(6));

        JComponent shown = input;
        JLabel counter = null;
        if (!wide && input.getPreferredSize().width > columnWidth - Theme.SPACE_L
                && (input instanceof javax.swing.JComboBox || input instanceof javax.swing.text.JTextComponent)) {
            UiFactory.setWidth(input, columnWidth - Theme.SPACE_L);   // never wider than its column
        }
        if (input instanceof JTextArea area) {
            JScrollPane scroll = new JScrollPane(area);
            scroll.setPreferredSize(new Dimension(wideWidth(), Math.max(64, area.getRows() * 20 + 14)));
            UiFactory.updateBorder(scroll);
            shown = scroll;
            Object max = area.getClientProperty(UiFactory.MAX_CHARS);
            if (max instanceof Integer limit) counter = counterFor(area, limit);
        }
        inputs.put(key, shown);
        block.add(leftAligned(shown));
        block.add(Box.createVerticalStrut(4));

        JLabel message = UiFactory.hint(hint == null || hint.isBlank() ? " " : hint);
        messages.put(key, message);
        hints.put(key, hint == null || hint.isBlank() ? " " : hint);
        JPanel under = new JPanel(new BorderLayout(Theme.SPACE_S, 0));
        under.setOpaque(false);
        under.add(message, BorderLayout.CENTER);
        if (counter != null) under.add(counter, BorderLayout.EAST);
        int width = wide ? wideWidth() : Math.max(shown.getPreferredSize().width, columnWidth - Theme.SPACE_L);
        under.setPreferredSize(new Dimension(width, 16));
        under.setMaximumSize(new Dimension(width, 16));
        block.add(leftAligned(under));

        // Every column has the same width, and GridBagLayout may never squeeze a field below it.
        Dimension size = block.getPreferredSize();
        size.width = Math.max(size.width, width);
        block.setPreferredSize(size);
        block.setMinimumSize(size);
        place(block, wide, new Insets(0, 0, Theme.SPACE_M, Theme.SPACE_L));
    }

    /** Adds a component across the whole form (a button row, a badge, a note). */
    public void addFull(JComponent component) {
        place(leftAligned(component), true, new Insets(Theme.SPACE_XS, 0, Theme.SPACE_S, 0));
    }

    /** The next field starts on a new line. */
    public void newRow() {
        if (column > 0) { column = 0; row++; }
    }

    private void place(JComponent block, boolean wide, Insets insets) {
        if (wide) newRow();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column;
        c.gridy = row;
        c.gridwidth = wide ? columns : 1;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = insets;
        add(block, c);
        if (wide) { row++; column = 0; }
        else if (++column == columns) { column = 0; row++; }
    }

    private int wideWidth() { return columns * columnWidth - Theme.SPACE_L; }

    private static JComponent leftAligned(JComponent component) {
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        holder.setOpaque(false);
        holder.add(component);
        holder.setAlignmentX(Component.LEFT_ALIGNMENT);
        return holder;
    }

    /** "12 / 500" under a text area; it turns red near the limit. */
    private static JLabel counterFor(JTextArea area, int limit) {
        JLabel counter = UiFactory.hint("0 / " + limit);
        Runnable update = () -> {
            int used = area.getText().length();
            counter.setText(used + " / " + limit);
            counter.setForeground(used >= limit * 0.9 ? Theme.ERROR : Theme.TEXT_MUTED);
        };
        area.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { update.run(); }
            @Override public void removeUpdate(DocumentEvent e) { update.run(); }
            @Override public void changedUpdate(DocumentEvent e) { update.run(); }
        });
        update.run();
        return counter;
    }

    /** Shows each error in red under its field, marks the input border red, focuses the first one. */
    public void showErrors(Map<String, String> errors) {
        clearErrors();
        JComponent first = null;
        for (Map.Entry<String, String> error : errors.entrySet()) {
            JComponent input = inputs.get(error.getKey());
            JLabel message = messages.get(error.getKey());
            if (input == null || message == null) continue;
            input.putClientProperty(UiFactory.ERROR_FLAG, Boolean.TRUE);
            if (hasBorder(input)) UiFactory.updateBorder(input);
            message.setText(error.getValue());
            message.setForeground(Theme.ERROR);
            message.setToolTipText(error.getValue());
            if (first == null) first = input;
        }
        if (first != null) {
            JComponent target = first instanceof JScrollPane scroll ? (JComponent) scroll.getViewport().getView() : first;
            target.requestFocusInWindow();
        }
    }

    /** Changes the grey hint under one field (e.g. when the allowed length depends on another choice). */
    public void showHint(String key, String hint) {
        hints.put(key, hint);
        JLabel message = messages.get(key);
        if (message != null) { message.setText(hint); message.setForeground(Theme.TEXT_MUTED); }
    }

    /** Removes all red errors and puts the hints back. */
    public void clearErrors() {
        for (String key : inputs.keySet()) {
            JComponent input = inputs.get(key);
            input.putClientProperty(UiFactory.ERROR_FLAG, Boolean.FALSE);
            if (hasBorder(input)) UiFactory.updateBorder(input);
            JLabel message = messages.get(key);
            message.setText(hints.get(key));
            message.setForeground(Theme.TEXT_MUTED);
            message.setToolTipText(null);
        }
    }

    /** Only real inputs get the red error border; option rows and labels only show the red message. */
    private static boolean hasBorder(JComponent input) {
        return input instanceof javax.swing.text.JTextComponent || input instanceof javax.swing.JComboBox
                || input instanceof javax.swing.JSpinner || input instanceof JScrollPane;
    }
}
