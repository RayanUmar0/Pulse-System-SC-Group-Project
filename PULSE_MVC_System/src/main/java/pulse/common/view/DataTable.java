package pulse.common.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import pulse.common.theme.Theme;
import pulse.common.theme.UiFactory;

/**
 * A themed table that is never an empty box:
 *  - with rows: a "5 records" line and a quick filter box on top, then the table (grows up to 10 rows);
 *  - without rows: one short message saying WHY it is empty and WHAT to do next.
 * Status words (CONFIRMED, CANCELLED, ACTIVE ...) are drawn as coloured pills.
 * The first column is always the record ID.
 */
public class DataTable extends JPanel {
    private final DefaultTableModel model;
    private final JTable table;
    private final TableRowSorter<TableModel> sorter;
    private final JScrollPane scroll;
    private final JLabel count = UiFactory.hint("");
    private final JTextField filter = UiFactory.textField(40);
    private final JLabel emptyMessage = new JLabel("", SwingConstants.CENTER);
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    public DataTable(String... columns) {
        super(new BorderLayout(0, Theme.SPACE_S));
        setOpaque(false);
        model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiFactory.styleTable(table);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.SURFACE);

        // top line: record count on the left, quick filter on the right
        JPanel top = new JPanel(new BorderLayout(Theme.SPACE_S, 0));
        top.setOpaque(false);
        top.add(count, BorderLayout.WEST);
        JPanel filterBox = new JPanel(new BorderLayout(Theme.SPACE_S, 0));
        filterBox.setOpaque(false);
        filterBox.add(UiFactory.hint("Filter rows"), BorderLayout.WEST);
        UiFactory.setWidth(filter, 220);
        filter.setToolTipText("Type any word to show only the matching rows");
        filterBox.add(filter, BorderLayout.EAST);
        top.add(filterBox, BorderLayout.EAST);
        filter.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JPanel withRows = new JPanel(new BorderLayout(0, Theme.SPACE_S));
        withRows.setOpaque(false);
        withRows.add(top, BorderLayout.NORTH);
        withRows.add(scroll, BorderLayout.CENTER);

        emptyMessage.setFont(Theme.FONT_BODY);
        emptyMessage.setForeground(Theme.TEXT_MUTED);
        UiFactory.Card empty = new UiFactory.Card();
        empty.setFill(Theme.BACKGROUND);
        empty.setLayout(new BorderLayout());
        empty.setBorder(BorderFactory.createEmptyBorder(18, 16, 18, 16));
        empty.add(emptyMessage);

        body.setOpaque(false);
        body.add(withRows, "rows");
        body.add(empty, "empty");
        add(body, BorderLayout.CENTER);
        setEmptyMessage("Nothing to show yet.");
        cards.show(body, "empty");
        resize(0);
    }

    /** Replaces all rows. When the list is empty the message is shown instead of the table. */
    public void setRows(List<Object[]> rows, String whenEmpty) {
        model.setRowCount(0);
        for (Object[] row : rows) model.addRow(row);
        filter.setText("");
        if (rows.isEmpty()) {
            setEmptyMessage(whenEmpty);
            cards.show(body, "empty");
        } else {
            cards.show(body, "rows");
        }
        updateCount();
        resize(rows.size());
    }

    /** Shows only the message (e.g. before the first search). */
    public void showMessage(String message) {
        model.setRowCount(0);
        setEmptyMessage(message);
        cards.show(body, "empty");
        resize(0);
    }

    /** The table is as tall as its rows (at least 3, at most Theme.TABLE_MAX_ROWS); the empty message is one line. */
    private void resize(int rows) {
        int visible = Math.max(3, Math.min(rows, Theme.TABLE_MAX_ROWS));
        scroll.setPreferredSize(new Dimension(600, 36 + visible * Theme.TABLE_ROW_HEIGHT));
        int height = rows == 0 ? 64 : 36 + visible * Theme.TABLE_ROW_HEIGHT + 44;
        body.setPreferredSize(new Dimension(600, height));
        revalidate();
        repaint();
    }

    private void applyFilter() {
        String text = filter.getText().trim();
        sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
        updateCount();
    }

    private void updateCount() {
        int shown = table.getRowCount();
        int total = model.getRowCount();
        count.setText(shown == total ? total + (total == 1 ? " record" : " records")
                : shown + " of " + total + " records match the filter");
    }

    private void setEmptyMessage(String message) {
        emptyMessage.setText("<html><div style='text-align:center;width:440px'>" + message + "</div></html>");
    }

    /** ID (column 0) of the selected row, or 0 when no row is selected. */
    public long selectedId() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return 0;
        Object value = model.getValueAt(table.convertRowIndexToModel(viewRow), 0);
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    /** Value of a column in the selected row ("" when nothing is selected). */
    public String selectedValue(int column) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return "";
        Object value = model.getValueAt(table.convertRowIndexToModel(viewRow), column);
        return value == null ? "" : String.valueOf(value);
    }

    /** Runs the action whenever the user selects a row. */
    public void onSelect(Runnable action) {
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) action.run();
        });
    }

    /** Sets a column width in pixels. */
    public void setColumnWidth(int column, int width) {
        table.getColumnModel().getColumn(column).setPreferredWidth(width);
    }

    public JTable getTable() { return table; }
}
