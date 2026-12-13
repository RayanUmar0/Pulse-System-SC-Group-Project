package pulse.view;

import java.awt.Color;
import java.awt.Font;
import javax.swing.UIManager;

/** One compact blue palette and readable typography shared across the app. */
public final class Theme {
    public static final Color NAVY = new Color(20, 66, 94);
    public static final Color BLUE = new Color(18, 119, 153);
    public static final Color BLUE_LIGHT = new Color(194, 225, 247);
    public static final Color PAGE = new Color(239, 247, 251);
    public static final Color WHITE = Color.WHITE;
    public static final Color TEXT = new Color(33, 54, 67);
    public static final Color MUTED = new Color(89, 112, 126);
    public static final Color BORDER = new Color(196, 216, 228);
    public static final Color ERROR = new Color(177, 46, 57);
    public static final Color SUCCESS = new Color(26, 113, 92);
    public static final Font BODY = new Font("Arial", Font.PLAIN, 14);
    public static final Font LABEL = new Font("Arial", Font.BOLD, 14);
    public static final Font TITLE = new Font("Arial", Font.BOLD, 24);
    public static final int INPUT_MIN_WIDTH = 104;
    public static final int INPUT_MAX_WIDTH = 380;
    public static final int INPUT_HEIGHT = 34;
    public static final int TEXT_AREA_WIDTH = 480;

    private Theme() { }

    public static void configure() {
        UIManager.put("Label.font", BODY);
        UIManager.put("Button.font", LABEL);
        UIManager.put("TextField.font", BODY);
        UIManager.put("PasswordField.font", BODY);
        UIManager.put("TextField.background", WHITE);
        UIManager.put("PasswordField.background", WHITE);
        UIManager.put("TextArea.background", WHITE);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("ComboBox.font", BODY);
        UIManager.put("Table.font", BODY);
        UIManager.put("TableHeader.font", LABEL);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", LABEL);
        UIManager.put("Panel.background", PAGE);
    }
}
