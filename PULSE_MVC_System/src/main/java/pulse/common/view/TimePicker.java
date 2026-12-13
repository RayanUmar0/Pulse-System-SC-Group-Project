package pulse.common.view;

import java.time.LocalTime;
import javax.swing.JComboBox;
import pulse.common.theme.UiFactory;

/** A time chooser with 15-minute steps (00:00 ... 23:45) instead of free text. */
public class TimePicker extends JComboBox<LocalTime> {

    public TimePicker(LocalTime initial) {
        for (int minutes = 0; minutes < 24 * 60; minutes += 15) {
            addItem(LocalTime.of(minutes / 60, minutes % 60));
        }
        setSelectedItem(initial);
        UiFactory.styleInput(this, pulse.common.theme.Theme.FIELD_SMALL);
    }

    public LocalTime getTime() { return (LocalTime) getSelectedItem(); }
}
