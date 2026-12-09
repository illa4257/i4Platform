package illa4257.i4Framework.desktop.jna.win32;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef;
import illa4257.i4Framework.base.FrameworkWindow;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.desktop.DesktopCompat;
import illa4257.i4Framework.desktop.DesktopFramework;
import illa4257.i4Utils.logger.i4Logger;

public class JNAWinCompat implements DesktopCompat {
    public static final i4Logger L = new i4Logger("JNAWinCompat").registerHandler(i4Logger.INSTANCE);

    public static Pointer getWindowPointer(final Window window) {
        if (window == null)
            return null;
        final FrameworkWindow fw = window.frameworkWindow.get();
        if (fw == null)
            return null;
        if (fw instanceof java.awt.Window)
            return Native.getWindowPointer((java.awt.Window) fw);
        return null;
    }

    @Override
    public void initThemeListener(final DesktopFramework framework) {
        new WinThemeDetector(framework).start();
    }

    @Override
    public void setDarkMode(final Window window, boolean enabled) {
        try {
            final Pointer p = getWindowPointer(window);
            if (p == null)
                return;
            DwmAPI.DwmSetWindowAttribute(new WinDef.HWND(p), DwmAPI.DWMWA_USE_IMMERSIVE_DARK_MODE,
                    new WinDef.BOOLByReference(new WinDef.BOOL(enabled)).getPointer(), 4);
        } catch (final Throwable ex) {
            L.log(ex);
        }
    }
}