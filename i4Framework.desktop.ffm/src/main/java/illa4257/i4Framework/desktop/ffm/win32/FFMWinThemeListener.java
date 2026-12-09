package illa4257.i4Framework.desktop.ffm.win32;

import illa4257.i4Framework.base.styling.BaseTheme;
import illa4257.i4Framework.desktop.DesktopFramework;
import illa4257.i4Utils.logger.i4Logger;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;

import static illa4257.i4Framework.desktop.ffm.win32.FFMWinCompat.L;

public class FFMWinThemeListener extends Thread {
    private static final Linker linker = Linker.nativeLinker();
    private static final SymbolLookup advAPI32 = SymbolLookup.libraryLookup("advapi32.dll", Arena.global());

    private static final int
            KEY_READ = 131097,
            REG_NOTIFY_CHANGE_LAST_SET = 4;

    private static final MethodHandle
            RegOpenKeyExW = linker.downcallHandle(
                    advAPI32.find("RegOpenKeyExW").orElseThrow(RuntimeException::new),
                    FunctionDescriptor.of(
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS
                    )
            ),
            RegQueryValueExW = linker.downcallHandle(
                    advAPI32.find("RegQueryValueExW").orElseThrow(RuntimeException::new),
                    FunctionDescriptor.of(
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS
                    )
            ),
            RegNotifyChangeKeyValue = linker.downcallHandle(
                    advAPI32.find("RegNotifyChangeKeyValue").orElseThrow(RuntimeException::new),
                    FunctionDescriptor.of(
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT
                    )
            ),
            RegCloseKey = linker.downcallHandle(
                    advAPI32.find("RegCloseKey").orElseThrow(RuntimeException::new),
                    FunctionDescriptor.of(
                            ValueLayout.JAVA_INT,
                            ValueLayout.ADDRESS
                    )
            );

    private static final MemorySegment
            HKEY_CURRENT_USER = MemorySegment.ofAddress(0x80000001L);

    private static final MemorySegment
            REGISTRY_PATH,
            REGISTRY_KEY;

    static {
        final Arena a = Arena.global();
        REGISTRY_PATH = a.allocateFrom("Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize\0", StandardCharsets.UTF_16LE);
        REGISTRY_KEY = a.allocateFrom("AppsUseLightTheme\0", StandardCharsets.UTF_16LE);
    }

    private static MemorySegment openKey(final Arena arena) throws Throwable {
        final MemorySegment r = arena.allocate(ValueLayout.ADDRESS);

        final int rc = (int) RegOpenKeyExW.invokeExact(
                HKEY_CURRENT_USER,
                REGISTRY_PATH,
                0,
                FFMWinThemeListener.KEY_READ,
                r
        );
        return switch (rc) {
            case 0 -> r.get(ValueLayout.ADDRESS, 0);
            case 2 -> null;
            default -> throw new RuntimeException("RegOpen " + rc);
        };
    }

    private static void closeKey(final MemorySegment hKey) {
        if (hKey != null && !hKey.equals(MemorySegment.NULL))
            try {
                RegCloseKey.invoke(hKey);
            } catch (final Throwable ex) {
                i4Logger.INSTANCE.e(ex);
            }
    }

    public final DesktopFramework framework;

    private boolean lastValue = false;

    public FFMWinThemeListener(final DesktopFramework framework) {
        this.framework = framework;
        setName("Theme Detector (Windows,FFM)");
        setDaemon(true);
        setPriority(Thread.MIN_PRIORITY);
        //noinspection AssignmentUsedAsCondition
        if (lastValue = isDark())
            framework.onSystemThemeChange("dark", BaseTheme.DARK);
    }

    public boolean isDark() {
        try (final Arena arena = Arena.ofConfined()) {
            final MemorySegment hKey = openKey(arena);
            if (hKey == null)
                return false;
            final MemorySegment
                    r = arena.allocate(ValueLayout.JAVA_INT),
                    cbData = arena.allocate(ValueLayout.JAVA_INT)
            ;
            cbData.set(ValueLayout.JAVA_INT, 0, Integer.BYTES);
            try {
                int rc = (int) RegQueryValueExW.invokeExact(
                        hKey,
                        REGISTRY_KEY,
                        MemorySegment.NULL,
                        MemorySegment.NULL,
                        r,
                        cbData
                );
                return switch (rc) {
                    case 0 -> r.get(ValueLayout.JAVA_INT, 0) == 0;
                    case 2 -> false;
                    default -> throw new RuntimeException("Reg Query Value " + rc);
                };
            } catch (Throwable e) {
                throw new RuntimeException(e);
            } finally {
                closeKey(hKey);
            }
        } catch (final Throwable ex) {
            throw new RuntimeException(ex);
        }
    }

    @Override
    public void run() {
        try (final Arena arena = Arena.ofConfined()) {
            final MemorySegment hKey = openKey(arena);
            if (hKey == null)
                return;
            final MemorySegment
                    r = arena.allocate(ValueLayout.JAVA_INT),
                    cbData = arena.allocate(ValueLayout.JAVA_INT);
            try {
                while (!isInterrupted()) {
                    int rc = (int) RegNotifyChangeKeyValue.invokeExact(
                            hKey,
                            0,
                            REG_NOTIFY_CHANGE_LAST_SET,
                            MemorySegment.NULL,
                            0
                    );
                    if (rc != 0)
                        throw new RuntimeException("Reg Notify failed " + rc);
                    cbData.set(ValueLayout.JAVA_INT, 0, Integer.BYTES);
                    rc = (int) RegQueryValueExW.invokeExact(
                            hKey,
                            REGISTRY_KEY,
                            MemorySegment.NULL,
                            MemorySegment.NULL,
                            r,
                            cbData
                    );
                    switch (rc) {
                        case 0:
                            final boolean v = r.get(ValueLayout.JAVA_INT, 0) == 0;
                            if (lastValue != v) {
                                lastValue = v;
                                framework.onSystemThemeChange(v ? "dark" : "light", v ? BaseTheme.DARK : BaseTheme.LIGHT);
                            }
                            break;
                        case 2:
                            L.w("Is the Registry ruined?");
                            break;
                        default:
                            throw new RuntimeException("Reg Query Value " + rc);
                    }
                }
            } finally {
                closeKey(hKey);
            }
        } catch (final Throwable ex) {
            L.e(ex);
        }
    }
}