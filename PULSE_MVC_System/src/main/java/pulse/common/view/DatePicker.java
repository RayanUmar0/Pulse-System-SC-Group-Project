package pulse.common.view;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import java.util.Calendar;
import pulse.common.theme.UiFactory;

/** A date chooser (spinner, yyyy-MM-dd) instead of free text, so the user cannot type an impossible date. */
public class DatePicker extends JSpinner {

    public DatePicker(LocalDate initial) {
        super(new SpinnerDateModel(toDate(initial), null, null, Calendar.DAY_OF_MONTH));
        setEditor(new JSpinner.DateEditor(this, "yyyy-MM-dd"));
        UiFactory.styleInput(this, pulse.common.theme.Theme.FIELD_SMALL);
    }

    /** The chosen date. */
    public LocalDate getDate() {
        return ((Date) getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public void setDate(LocalDate date) {
        setValue(toDate(date == null ? LocalDate.now() : date));
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
