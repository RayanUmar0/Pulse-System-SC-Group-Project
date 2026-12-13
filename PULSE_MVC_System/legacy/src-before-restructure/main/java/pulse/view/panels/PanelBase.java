package pulse.view.panels;

import pulse.model.entity.Domain.UserAccount;
import pulse.view.FormSupport;
import pulse.view.Ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

/** Shared presentation helpers. Views call controllers; SQL remains in repositories. */
public abstract class PanelBase extends JPanel {
    protected final UserAccount user;
    protected final JLabel status = Ui.status();
    protected final FormSupport form = new FormSupport(status);
    private final Map<String,Integer> latestByKey = new HashMap<>();

    protected PanelBase(UserAccount user, String title, String description) {
        super(new BorderLayout(0, 12));
        this.user = user;
        JPanel page = Ui.page(title, description);
        add(page, BorderLayout.NORTH);
        setBackground(pulse.view.Theme.PAGE);
    }

    protected final void setContent(Component content) {
        add(content, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(status, BorderLayout.CENTER);
        footer.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 2, 0, 2));
        add(footer, BorderLayout.SOUTH);
    }

    protected final void setStatus(String message, boolean error) { Ui.message(status, message, error); }

    /** Keeps JDBC work away from Swing's event thread and ignores stale live-search responses. */
    protected final <T> void load(SqlOperation<T> operation, Consumer<T> success, String workingText) {
        runLoad(null, 0, operation, success, workingText);
    }

    /** For changing search inputs: only the newest result for this key updates the screen. */
    protected final <T> void loadLatest(String key, SqlOperation<T> operation, Consumer<T> success, String workingText) {
        int version = latestByKey.merge(key, 1, Integer::sum);
        runLoad(key, version, operation, success, workingText);
    }

    private <T> void runLoad(String key, int version, SqlOperation<T> operation, Consumer<T> success, String workingText) {
        setStatus(workingText, false);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.run(); }
            @Override protected void done() {
                if (key != null && !Integer.valueOf(version).equals(latestByKey.get(key))) return;
                try {
                    success.accept(get());
                    if (status.getText().equals(workingText)) setStatus(" ", false);
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    form.error(cause instanceof Exception e ? e : new Exception(cause));
                }
            }
        }.execute();
    }

    @FunctionalInterface
    protected interface SqlOperation<T> { T run() throws Exception; }
}
