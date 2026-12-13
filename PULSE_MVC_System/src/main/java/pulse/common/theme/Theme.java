package pulse.common.theme;

import java.awt.Color;
import java.awt.Font;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/**
 * The ONE place for every PULSE color, font and size (see docs/THEME.md).
 * Navy = structure, teal-blue = primary action, light blue = selection and success.
 * Red only for errors and destructive actions. Screens never set their own colors: they use UiFactory.
 */
public final class Theme {
    private Theme() { }

    // ---- colors ----
    public static final Color NAVY = new Color(0x14425E);
    public static final Color PRIMARY = new Color(0x127799);
    public static final Color PRIMARY_HOVER = new Color(0x0F6683);
    public static final Color PRIMARY_PRESSED = new Color(0x0C5670);
    public static final Color SELECTED = new Color(0xC2E1F7);
    public static final Color BACKGROUND = new Color(0xEFF7FB);
    public static final Color SURFACE = new Color(0xFFFFFF);
    public static final Color ROW_ALT = new Color(0xF6FBFE);
    public static final Color TEXT = new Color(0x213643);
    public static final Color TEXT_MUTED = new Color(0x59707E);
    public static final Color TEXT_ON_DARK = new Color(0xFFFFFF);
    public static final Color BORDER = new Color(0xC4D8E4);
    public static final Color DISABLED_BG = new Color(0xE6EEF3);
    public static final Color DISABLED_TEXT = new Color(0x9AAAB5);
    public static final Color ERROR = new Color(0xB3261E);
    public static final Color ERROR_BG = new Color(0xFDECEA);
    public static final Color SUCCESS_TEXT = NAVY;      // shown on SELECTED background
    public static final Color SUCCESS_BG = SELECTED;
    public static final Color DEMO_TEXT = NAVY;
    public static final Color DEMO_BORDER = PRIMARY;
    public static final Color DEMO_BG = BACKGROUND;
    public static final Color NAVY_DARK = new Color(0x0E3249);      // sidebar brand area
    public static final Color SIDEBAR_HOVER = new Color(0x1C5375);  // menu item under the mouse
    public static final Color SIDEBAR_TEXT = new Color(0xB9D3E3);   // inactive menu text, section labels
    public static final Color PRIMARY_TINT = new Color(0xE1F0F7);   // icon circles, table header, info pills

    // ---- fonts (Arial only) ----
    public static final String FONT_FAMILY = "Arial";
    public static final Font FONT_PAGE_TITLE = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_SECTION = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_LABEL = new Font(FONT_FAMILY, Font.BOLD, 13);   // label above a field
    public static final Font FONT_HERO = new Font(FONT_FAMILY, Font.BOLD, 26);    // greeting on Home
    public static final Font FONT_STAT = new Font(FONT_FAMILY, Font.BOLD, 30);    // numbers on Home

    // ---- sizes (8 px grid: spacing 4, 8, 16, 24 only) ----
    public static final int SPACE_XS = 4;
    public static final int SPACE_S = 8;
    public static final int SPACE_M = 16;
    public static final int SPACE_L = 24;
    public static final int INPUT_HEIGHT = 34;
    public static final int BUTTON_HEIGHT = 36;
    public static final int BUTTON_MIN_WIDTH = 100;
    public static final int BUTTON_PADDING_X = 16;
    public static final int SIDEBAR_WIDTH = 232;
    public static final int HEADER_HEIGHT = 64;
    public static final int TABLE_ROW_HEIGHT = 36;
    public static final int INPUT_WIDTH = 296;      // default width of dropdowns and medium text fields
    public static final int FIELD_SMALL = 170;      // phone, money, numbers, dates, times
    public static final int FIELD_MEDIUM = 296;     // names, emails, cities (up to about 100 characters)
    public static final int FORM_COLUMN = 320;      // one column of a FormGrid
    public static final int RADIUS = 12;            // card corners
    public static final int TABLE_MAX_ROWS = 10;    // a table grows up to this many rows, then scrolls

    /** Sets Swing defaults once at start-up so dialogs and option panes also use the theme. */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look and feel is fine too
        }
        FontUIResource body = new FontUIResource(FONT_BODY);
        String[] fontKeys = { "Button.font", "Label.font", "TextField.font", "PasswordField.font",
                "TextArea.font", "ComboBox.font", "Table.font", "TableHeader.font", "RadioButton.font",
                "CheckBox.font", "List.font", "OptionPane.messageFont", "OptionPane.buttonFont",
                "Spinner.font", "FormattedTextField.font", "ToolTip.font", "MenuItem.font" };
        for (String key : fontKeys) UIManager.put(key, body);
        UIManager.put("Panel.background", new ColorUIResource(BACKGROUND));
        UIManager.put("OptionPane.background", new ColorUIResource(SURFACE));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(TEXT));
        UIManager.put("Label.foreground", new ColorUIResource(TEXT));
        UIManager.put("ComboBox.background", new ColorUIResource(SURFACE));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(SELECTED));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("List.selectionBackground", new ColorUIResource(SELECTED));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("Table.selectionBackground", new ColorUIResource(SELECTED));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(SELECTED));
        UIManager.put("TextArea.selectionBackground", new ColorUIResource(SELECTED));
        UIManager.put("RadioButton.background", new ColorUIResource(SURFACE));
        UIManager.put("CheckBox.background", new ColorUIResource(SURFACE));
        UIManager.put("ScrollBar.thumb", new ColorUIResource(BORDER));
        UIManager.put("Button.background", new ColorUIResource(SURFACE));
        UIManager.put("ToolTip.background", new ColorUIResource(SURFACE));
        UIManager.put("ToolTip.foreground", new ColorUIResource(TEXT));
        UIManager.put("TextField.inactiveBackground", new ColorUIResource(DISABLED_BG));
        UIManager.put("TextField.inactiveForeground", new ColorUIResource(DISABLED_TEXT));
    }
}
