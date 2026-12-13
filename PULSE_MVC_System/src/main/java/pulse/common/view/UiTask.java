package pulse.common.view;

import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;
import pulse.common.db.DbErrors;
import pulse.common.result.Result;

/**
 * Runs a Controller call in the background (SwingWorker) so the screen never freezes,
 * shows "Loading..." in the status line meanwhile, then hands the Result back on the Swing thread.
 * Usage in a View:  UiTask.run(this, () -> controller.saveX(...), result -> show(result));
 */
public final class UiTask {
    private UiTask() { }

    public static <T> void run(BasePanel panel, Supplier<Result<T>> work, Consumer<Result<T>> whenDone) {
        if (panel != null) panel.showLoading();
        new SwingWorker<Result<T>, Void>() {
            @Override
            protected Result<T> doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                Result<T> result;
                try {
                    result = get();
                } catch (Exception exception) {
                    DbErrors.log(exception);
                    result = Result.fail("Something went wrong. Please try again.");
                }
                if (panel != null) panel.finishLoading();
                whenDone.accept(result);
            }
        }.execute();
    }
}
