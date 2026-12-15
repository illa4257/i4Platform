package illa4257.i4Framework.desktop;

import illa4257.i4Framework.base.Framework;
import illa4257.i4Framework.base.FileChooser;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.base.graphics.Sprite;
import illa4257.i4Framework.desktop.awt.AWTFileChooser;
import illa4257.i4Framework.desktop.awt.BufImgRef;
import illa4257.i4Framework.desktop.jna.win32.JNAWinCompat;
import illa4257.i4Utils.JavaInfo;
import illa4257.i4Utils.MiniUtil;
import illa4257.i4Utils.math.Vector2;
import illa4257.i4Framework.base.graphics.Image;
import illa4257.i4Framework.base.styling.BaseTheme;
import illa4257.i4Framework.desktop.cheerpj.CheerpJThemeDetector;
import illa4257.i4Framework.desktop.jna.win32.WinFileChooser;
import illa4257.i4Utils.Arch;
import illa4257.i4Utils.logger.i4Logger;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Objects;
import java.util.function.BiConsumer;

public abstract class DesktopFramework extends Framework {
    public static final i4Logger L = new i4Logger("DesktopFramework").registerHandler(i4Logger.INSTANCE);

    private final Object l = new Object();

    private final String appName;

    private volatile boolean startThemeDetector = true;

    private final File appDataDir, localAppDataDir, appDir, tmpDir, cacheDir;

    public static final DesktopCompat compatibility;

    private static DesktopCompat initCompat() {
        if (Arch.JVM.IS_WINDOWS) {
            try {
                final Object linker = Class.forName("java.lang.foreign.Linker").getMethod("nativeLinker").invoke(null);
                if (linker != null)
                    return (DesktopCompat) Objects.requireNonNull(
                            Class.forName("illa4257.i4Framework.desktop.ffm.win32.FFMWinCompat")
                                    .getConstructor().newInstance());
            } catch (final Throwable ex) {
                if (!(ex instanceof ClassNotFoundException))
                    L.d(ex);
            }
            if (JavaInfo.CURRENT.canDynamicLoad)
                try {
                    return new JNAWinCompat();
                } catch (final Throwable ignored) {}
        }
        return DesktopCompat.NONE;
    }

    static {
        compatibility = initCompat();
    }

    public DesktopFramework(final String appName) {
        this.appName = appName;
        System.setProperty("apple.awt.application.name", appName);
        System.setProperty("com.apple.mrj.application.apple.menu.about.name", appName);

        appDir = MiniUtil.getPathFile(DesktopFramework.class);

        if (Arch.JVM.IS_WINDOWS) {
            if (Arch.JVM.osVer.major >= 6) {
                appDataDir = new File(System.getenv("APPDATA"), appName);
                localAppDataDir = new File(System.getenv("LOCALAPPDATA"), appName);
            } else {
                final String home = System.getProperty("user.home");
                appDataDir = new File(home, "Application Data/" + appName);
                localAppDataDir = new File(home, "Local Settings/Application Data/" + appName);
            }
            tmpDir = null;
            cacheDir = new File(System.getProperty("java.io.tmpdir"), appName);
        } else if (Arch.JVM.IS_MACOS) {
            appDataDir = null;
            localAppDataDir = new File(System.getProperty("user.home"), "Library/Application Support/" + appName);
            cacheDir = new File(System.getProperty("user.home"), "Library/Caches/" + appName);
            tmpDir = new File(System.getProperty("java.io.tmpdir"), appName);
        } else {
            appDataDir = null;
            localAppDataDir = new File(System.getProperty("user.home"), ".local/share/" + appName);
            tmpDir = new File(System.getProperty("java.io.tmpdir"), appName);
            cacheDir = new File(System.getProperty("user.home"), ".cache/" + appName);
        }

        Framework.registerFramework(this);
    }

    protected static void setDarkMode(final Window window, final boolean enabled) {
        if (Arch.REAL.IS_WINDOWS && (
                    Arch.REAL.osVer.major > 11 ||
                    (Arch.REAL.osVer.major == 10 && Arch.REAL.osVer.build >= 1903) ||
                    (Arch.REAL.osVer.major == 11 && Arch.REAL.osVer.build >= 22000)
                )
        )
            compatibility.setDarkMode(window, enabled);
    }

    @Override
    public FileChooser newFileChooser() {
        if (Arch.REAL.IS_WINDOWS)
            try {
                return new WinFileChooser();
            } catch (final Throwable ex) {
                L.log(ex);
            }
        try {
            return new AWTFileChooser();
        } catch (final Throwable ex) {
            L.log(ex);
        }
        return super.newFileChooser();
    }

    @Override
    public boolean addThemeListener(final BiConsumer<String, BaseTheme> listener) {
        if (!super.addThemeListener(listener))
            return false;
        if (!startThemeDetector)
            return true;
        final boolean s;
        synchronized (l) {
            //noinspection AssignmentUsedAsCondition
            if (s = startThemeDetector)
                startThemeDetector = false;
        }
        if (!s)
            return true;
        try {
            startThemeDetector = false;
            if (Arch.REAL.IS_WINDOWS) {
                if (Arch.REAL.osVer.major >= 10)
                    compatibility.initThemeListener(this);
            } else if (Arch.REAL.IS_LINUX)
                (Arch.REAL.IS_CHEERPJ ? new CheerpJThemeDetector(this) :
                        new GnomeThemeDetector(this)).start();
            else
                L.w("Unsupported environment.");
        } catch (final Throwable ex) {
            L.w("Failed to initialize theme listener.");
            L.w(ex);
        }
        onThemeDetectorInit();
        return true;
    }

    protected void onThemeDetectorInit() {}

    @Override public void onSystemThemeChange(final String theme, final BaseTheme baseTheme) { super.onSystemThemeChange(theme, baseTheme); }

    @Override
    public Sprite getSprite(InputStream inputStream) throws IOException {
        if (!inputStream.markSupported())
            inputStream = new BufferedInputStream(inputStream);
        inputStream.mark(65536);
        try {
            final BufferedImage i = ImageIO.read(inputStream);
            if (i != null)
                return new Image(i.getWidth(), i.getHeight(), BufImgRef.class, new BufImgRef(i));
        } catch (final Throwable ex) {
            if (ex instanceof IOException)
                throw (IOException) ex;
            throw new IOException(ex);
        }
        inputStream.reset();
        return super.getSprite(inputStream);
    }

    @Override
    public void writeImage(final Image image, final String format, final OutputStream outputStream) throws IOException {
        try {
            ImageIO.write(BufImgRef.get(image), format, outputStream);
        } catch (final Exception ignored) {
            super.writeImage(image, format, outputStream);
        }
    }

    @Override public File getAppDataDir() { return appDataDir; }
    @Override public File getLocalAppDataDir() { return localAppDataDir; }
    @Override public File getAppDir() { return appDir; }
    @Override public File getTmpDir() { return tmpDir; }
    @Override public File getCacheDir() { return cacheDir; }

    @Override
    public String getClipboardText() {
        try {
            return (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
        } catch (final Exception ex) {
            L.e(ex);
            return null;
        }
    }

    @Override
    public boolean setClipboardText(final CharSequence seq) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(seq instanceof String ? (String) seq : String.valueOf(seq)), null);
            return true;
        } catch (final Exception ex) {
            L.e(ex);
            return false;
        }
    }

    public static Vector2 rectToV2(final Rectangle2D rect) {
        return new Vector2((float) rect.getWidth(), (float) rect.getHeight());
    }
}