package pulse.common.view;

import java.time.LocalTime;
import javax.swing.JComboBox;
import pulse.common.theme.UiFactory;

/** A time chooser with a bounded range and 15-minute steps instead of free text. */
public class TimePicker extends JComboBox<LocalTime> {

    public TimePicker(LocalTime initial, LocalTime first, LocalTime last) {
        setTimeRange(first, last, initial);
        UiFactory.styleInput(this, pulse.common.theme.Theme.FIELD_SMALL);
    }

    /** Replaces choices while preserving the current value when it still fits the range. */
    public void setTimeRange(LocalTime first, LocalTime last) {
        setTimeRange(first, last, getTime());
    }

    private void setTimeRange(LocalTime first, LocalTime last, LocalTime preferred) {
        if (first == null || last == null || last.isBefore(first)) {
            throw new IllegalArgumentException("Time picker range is invalid.");
        }
        removeAllItems();
        for (LocalTime time = first; !time.isAfter(last); time = time.plusMinutes(15)) {
            addItem(time);
        }
        if (preferred != null && !preferred.isBefore(first) && !preferred.isAfter(last)) setSelectedItem(preferred);
        else if (getItemCount() > 0) setSelectedIndex(0);
    }

    public LocalTime getTime() { return (LocalTime) getSelectedItem(); }
}
