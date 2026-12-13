package pulse.common.view;

import java.util.function.Supplier;

/**
 * One item of the sidebar: a key (used by Navigator), the menu text, the owner (shown as a hint)
 * and how to create the screen. The lists per role are in pulse.AppScreens.
 */
public class ScreenEntry {
    private final String key;
    private final String menuText;
    private final String owner;
    private final String description;
    private final Supplier<BasePanel> factory;

    /** description = one short line shown on the Home quick-action tile. */
    public ScreenEntry(String key, String menuText, String owner, String description, Supplier<BasePanel> factory) {
        this.key = key;
        this.menuText = menuText;
        this.owner = owner;
        this.description = description;
        this.factory = factory;
    }

    public String getKey() { return key; }
    public String getMenuText() { return menuText; }
    public String getOwner() { return owner; }
    public String getDescription() { return description; }
    public BasePanel create() { return factory.get(); }
}
