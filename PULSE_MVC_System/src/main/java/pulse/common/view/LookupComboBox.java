package pulse.common.view;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import pulse.common.model.LookupItem;
import pulse.common.theme.UiFactory;

/**
 * A dropdown filled from the database. The first item is always a placeholder (id 0) such as
 * "Select a laboratory" (required) or "Any specialty" (optional filter), so it is never empty.
 *
 * editable = true  -> the user may also TYPE a new value (specialty, city, test category);
 *                    typing filters the list; the Controller saves a new value with findOrCreate().
 * editable = false -> pick from the list only (laboratory, lab test, disease, doctor).
 */
public class LookupComboBox extends JComboBox<LookupItem> {
    private final LookupItem placeholder;
    private final List<LookupItem> allItems = new ArrayList<>();

    public LookupComboBox(String placeholderText, boolean editable) {
        this.placeholder = new LookupItem(0, placeholderText);
        setEditable(editable);
        UiFactory.styleInput(this);
        setItems(new ArrayList<>());
        if (editable) {
            JTextField editor = (JTextField) getEditor().getEditorComponent();
            editor.setBorder(javax.swing.BorderFactory.createEmptyBorder());
            editor.addKeyListener(new KeyAdapter() {
                @Override
                public void keyReleased(KeyEvent event) {
                    int key = event.getKeyCode();
                    if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_UP || key == KeyEvent.VK_DOWN
                            || key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_LEFT || key == KeyEvent.VK_RIGHT) {
                        return;
                    }
                    filter(editor.getText());
                }
            });
        }
    }

    /** Replaces the options (placeholder stays first). Called after the Controller loaded the list. */
    public void setItems(List<LookupItem> items) {
        allItems.clear();
        allItems.addAll(items);
        DefaultComboBoxModel<LookupItem> model = new DefaultComboBoxModel<>();
        model.addElement(placeholder);
        for (LookupItem item : items) model.addElement(item);
        setModel(model);
        setSelectedIndex(0);
    }

    /** Type-ahead: shows only the options that contain the typed text. */
    private void filter(String typed) {
        JTextField editor = (JTextField) getEditor().getEditorComponent();
        DefaultComboBoxModel<LookupItem> model = new DefaultComboBoxModel<>();
        String needle = typed.toLowerCase(Locale.ROOT).trim();
        for (LookupItem item : allItems) {
            if (needle.isEmpty() || item.getName().toLowerCase(Locale.ROOT).contains(needle)) model.addElement(item);
        }
        setModel(model);
        model.setSelectedItem(null);
        editor.setText(typed);
        if (isShowing()) {
            if (model.getSize() > 0) showPopup(); else hidePopup();
        }
    }

    /** The id of the chosen option, or 0 for the placeholder / a newly typed value. */
    public long selectedId() {
        Object selected = isEditable() ? getEditor().getItem() : getSelectedItem();
        if (selected instanceof LookupItem item) return item.getId();
        String text = selected == null ? "" : selected.toString().trim();
        for (LookupItem item : allItems) {
            if (item.getName().equalsIgnoreCase(text)) return item.getId();
        }
        return 0;
    }

    /** The visible text of the choice ("" for the placeholder). For editable boxes this is what the user typed. */
    public String selectedText() {
        Object selected = isEditable() ? getEditor().getItem() : getSelectedItem();
        String text = selected == null ? "" : selected.toString().trim();
        return text.equals(placeholder.getName()) ? "" : text;
    }

    /** Selects the option with this id (the placeholder when not found). */
    public void selectById(long id) {
        for (int i = 0; i < getItemCount(); i++) {
            if (getItemAt(i).getId() == id) { setSelectedIndex(i); return; }
        }
        setSelectedIndex(0);
    }

    /** Selects the option with this text, or shows the text as typed (editable boxes). */
    public void selectByName(String name) {
        if (name == null || name.isBlank()) { setSelectedIndex(0); return; }
        for (int i = 0; i < getItemCount(); i++) {
            if (getItemAt(i).getName().equalsIgnoreCase(name)) { setSelectedIndex(i); return; }
        }
        if (isEditable()) getEditor().setItem(name); else setSelectedIndex(0);
    }
}
