package pulse.view;

import pulse.validation.ValidationException;

import java.awt.Color;
import java.awt.Component;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.border.Border;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;

/** Connects controller validation errors back to the relevant visible input. */
public final class FormSupport {
    private final Map<String,JComponent> fields = new LinkedHashMap<>();
    private final Map<JComponent,Border> originalBorders = new java.util.IdentityHashMap<>();
    private final JLabel status;

    public FormSupport(JLabel status) { this.status=status; }
    public void bind(String fieldName, JComponent component) {
        fields.put(fieldName,component);
        originalBorders.putIfAbsent(component,component.getBorder());
    }
    public void clear() {
        for (JComponent component : fields.values()) component.setBorder(originalBorders.get(component));
        Ui.message(status," ",false);
    }
    public void success(String message) {
        clear(); Ui.message(status,message,false);
    }
    public void error(Exception exception) {
        clear();
        if (exception instanceof ValidationException validation) {
            JComponent field=fields.get(validation.field());
            if (field!=null) {
                field.setBorder(BorderFactory.createLineBorder(Theme.ERROR,2));
                field.requestFocusInWindow();
            }
            Ui.message(status,validation.getMessage(),true);
        } else {
            String message = exception.getMessage();
            Ui.message(status, message == null || message.isBlank() ? "The operation failed. Check the database connection and try again." : message, true);
        }
    }
}
