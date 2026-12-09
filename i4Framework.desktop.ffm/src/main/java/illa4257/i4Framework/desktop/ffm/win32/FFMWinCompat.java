package illa4257.i4Framework.desktop.ffm.win32;

import illa4257.i4Framework.base.FrameworkWindow;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.desktop.DesktopCompat;
import illa4257.i4Framework.desktop.DesktopFramework;
import illa4257.i4Utils.Arch;
import illa4257.i4Utils.annotations.Export;
import illa4257.i4Utils.annotations.NotNull;
import illa4257.i4Utils.logger.i4Logger;

import java.awt.*;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Function;

@Export
public class FFMWinCompat implements DesktopCompat {
    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;

    public static final i4Logger L = new i4Logger("FFMWinCompat").registerHandler(i4Logger.INSTANCE);

    private static final Linker linker = Linker.nativeLinker();
    private static final SymbolLookup
            dwmAPI = SymbolLookup.libraryLookup("dwmapi.dll", Arena.global());

    private static final MethodHandle
            DwmSetWindowAttribute = linker.downcallHandle(
                    dwmAPI.find("DwmSetWindowAttribute").orElseThrow(RuntimeException::new),
                    FunctionDescriptor.of(
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT
                    )
            );

    private static final Function<java.awt.Window, MemorySegment> awtHWNDGetter;

    private static Field getField(Class<?> c) {
        for (; c != null; c = c.getSuperclass())
            try {
                return c.getDeclaredField("hwnd");
            } catch (final Throwable ignored) {}
        throw new RuntimeException("No hwnd field");
    }

    static {
        Function<java.awt.Window, MemorySegment> f = ignored -> null;
        if (Arch.JVM.IS_WINDOWS)
            try {
                final Class<?> uc = Class.forName("sun.misc.Unsafe");
                Field field = uc.getDeclaredField("theUnsafe");
                field.setAccessible(true);
                final Object u = field.get(null);
                final Method
                        objectFieldOffset = uc.getMethod("objectFieldOffset", Field.class),
                        getObject = uc.getMethod("getObject", Object.class, long.class),
                        getLong = uc.getMethod("getLong", Object.class, long.class);
                final long offset = (long) objectFieldOffset
                        .invoke(u, Component.class.getDeclaredField("peer"));
                final ClassValue<Long> hwndOffset = new ClassValue<>() {
                    @Override
                    protected Long computeValue(@NotNull final Class<?> peer) {
                        try {
                            return (long) objectFieldOffset.invoke(u, getField(peer));
                        } catch (Throwable ex) {
                            L.e(ex);
                        }
                        return null;
                    }
                };
                f = w -> {
                    try {
                        final Object peer = getObject.invoke(u, w, offset);
                        if (peer == null)
                            return null;
                        final Long o = hwndOffset.get(peer.getClass());
                        if (o == null)
                            return null;
                        return MemorySegment.ofAddress((long) getLong.invoke(u, peer, o));
                    } catch (final Throwable ex) {
                        L.e(ex);
                    }
                    return null;
                };
            } catch (final Throwable ex) {
                L.e(ex);
            }
        awtHWNDGetter = f;
    }

    public static MemorySegment getHWND(final Window window) {
        if (window == null || !Arch.JVM.IS_WINDOWS)
            return null;
        final FrameworkWindow fw = window.frameworkWindow.get();
        if (fw == null)
            return null;
        if (fw instanceof java.awt.Window w && w.isDisplayable() && !w.isLightweight())
            return awtHWNDGetter.apply(w);
        return null;
    }

    @Override
    public void initThemeListener(final DesktopFramework framework) {
        new FFMWinThemeListener(framework).start();
    }

    @Override
    public void setDarkMode(final Window window, final boolean enabled) {
        final MemorySegment hwnd = getHWND(window);
        if (hwnd == null)
            return;
        try (final Arena a = Arena.ofConfined()) {
            final MemorySegment value = a.allocate(ValueLayout.JAVA_INT);
            value.set(ValueLayout.JAVA_INT, 0, enabled ? 1 : 0);
            int rc = (int) DwmSetWindowAttribute.invokeExact(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, value, 4);
            if (rc != 0)
                L.w("Can't set immersive mode, result=" + rc);
        } catch (final Throwable ex) {
            L.e(ex);
        }
    }
}