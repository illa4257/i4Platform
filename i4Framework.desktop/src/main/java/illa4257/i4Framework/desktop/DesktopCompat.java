package illa4257.i4Framework.desktop;

import illa4257.i4Framework.base.components.Window;

public interface DesktopCompat {
    DesktopCompat NONE = new DesktopCompat() {};

    default void initThemeListener(final DesktopFramework framework) {}
    default void setDarkMode(final Window window, final boolean enabled) {}
}