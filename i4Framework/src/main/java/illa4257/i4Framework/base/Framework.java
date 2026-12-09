package illa4257.i4Framework.base;

import illa4257.i4Framework.base.capabilities.Bluetooth;
import illa4257.i4Framework.base.components.Button;
import illa4257.i4Framework.base.components.Component;
import illa4257.i4Framework.base.components.Label;
import illa4257.i4Framework.base.components.impl.FileChooserFallback;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.base.events.Event;
import illa4257.i4Framework.base.events.components.ActionEvent;
import illa4257.i4Framework.base.events.components.VisibleEvent;
import illa4257.i4Framework.base.graphics.Sprite;
import illa4257.i4Framework.base.points.ops.PPointAdd;
import illa4257.i4Framework.base.points.ops.PPointSubtract;
import illa4257.i4Framework.base.points.Point;
import illa4257.i4Framework.base.points.PointSet;
import illa4257.i4Framework.base.points.numbers.NumberPointMultiplier;
import illa4257.i4Framework.base.styling.*;
import illa4257.i4Framework.base.graphics.Image;
import illa4257.i4Framework.base.utils.SVGParser;
import illa4257.i4Utils.annotations.Export;
import illa4257.i4Utils.annotations.NotNull;
import illa4257.i4Utils.io.IOs;
import illa4257.i4Utils.logger.i4Logger;
import illa4257.i4Utils.res.ResourceProvider;
import illa4257.i4Utils.web.i4URI;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import java.util.function.Function;

import static illa4257.i4Framework.base.styling.Unit.DP;

public abstract class Framework implements ResourceProvider {
    public static final i4Logger L = new i4Logger("i4Framework")
            .registerHandler(i4Logger.INSTANCE);
    private static final boolean IS_DEV = "dev".equals(System.getProperty("env", "production"));
    private static final ConcurrentLinkedQueue<Framework> frameworks = new ConcurrentLinkedQueue<>();

    public static void registerFramework(final Framework framework) {
        frameworks.add(framework);
    }

    public static boolean isThread(final Component component) {
        for (final Framework f : frameworks)
            if (f.isUIThread(component))
                return true;
        return false;
    }

    /// Global stylesheet
    public final Stylesheet stylesheet = new Stylesheet();

    protected final Object updateNotifier = new Object();
    protected volatile boolean isUpdated = true;

    protected volatile boolean isSystemTheme = true;
    protected volatile String systemTheme = "light", customTheme = "light";
    protected volatile BaseTheme systemBaseTheme = BaseTheme.LIGHT, customBaseTheme = BaseTheme.LIGHT;

    private final Object systemThemeLocker = new Object();
    private final ConcurrentLinkedQueue<BiConsumer<String, BaseTheme>> themeListeners = new ConcurrentLinkedQueue<>();

    public volatile ResourceProvider styleResProvider = this;

    public boolean isSystemTheme() { return isSystemTheme; }

    /**
     * Expected values are typically {@code light} or {@code dark}.<br>
     * Format is {@code themeName}, but it can generally be any.
     *
     * @return The currently active theme.<br>
     * If {@link #isSystemTheme()} is true, returns the system-defined theme.<br>
     * Otherwise, returns the manually set custom theme.
     */
    public String getTheme() { return isSystemTheme ? systemTheme : customTheme; }

    public BaseTheme getBaseTheme() { return isSystemTheme ? systemBaseTheme : customBaseTheme; }

    protected void onSystemThemeChange(final String theme, final BaseTheme baseTheme) {
        if (theme == null)
            return;
        synchronized (systemThemeLocker) {
            if (theme.equals(systemTheme))
                return;
            systemTheme = theme;
            systemBaseTheme = baseTheme != null ? baseTheme : BaseTheme.LIGHT;
            if (isSystemTheme)
                try {
                    themeListeners.forEach(l -> l.accept(theme, baseTheme != null ? baseTheme : BaseTheme.LIGHT));
                } catch (final Throwable ex) {
                    i4Logger.INSTANCE.log(ex);
                }
        }
    }

    public void setTheme(final String theme, final BaseTheme baseTheme, final boolean followSystem) {
        isSystemTheme = followSystem;
        customTheme = theme;
        customBaseTheme = baseTheme;
        if (!isSystemTheme)
            try {
                themeListeners.forEach(l -> l.accept(theme, baseTheme));
            } catch (final Throwable ex) {
                i4Logger.INSTANCE.log(ex);
            }
    }

    public abstract void fireAllWindows(final Function<Window, Event> event);

    public boolean addThemeListener(final BiConsumer<String, BaseTheme> listener) { return themeListeners.add(listener); }
    public boolean removeThemeListener(final BiConsumer<String, BaseTheme> listener) { return themeListeners.remove(listener); }

    public void updated() {
        isUpdated = true;
        synchronized (updateNotifier) {
            updateNotifier.notify();
        }
    }

    public boolean nextUpdate() throws InterruptedException {
        if (isUpdated) {
            isUpdated = false;
            return true;
        }
        synchronized (updateNotifier) {
            if (isUpdated) {
                isUpdated = false;
                return true;
            }
            updateNotifier.wait();
        }
        isUpdated = false;
        return false;
    }

    public abstract boolean isUIThread(final Component component);
    public abstract void invokeLater(final Runnable runnable);

    @Override
    public InputStream openResource(final URI uri) throws IOException {
        if (uri.getPath() == null)
            throw new IOException("No path");
        final InputStream is = ClassLoader.getSystemResourceAsStream(uri.getPath().startsWith("/") ?
                uri.getPath().substring(1) : uri.getPath());
        if (is == null)
            throw new IOException("No resource " +
                    (uri.getPath().startsWith("/") ? uri.getPath().substring(1) : uri.getPath()));
        return is;
    }

    public Sprite getSprite(InputStream inputStream) throws IOException {
        final BufferedReader r = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        r.mark(4);
        if (
                IOs.readChar(r) == '<' &&
                IOs.readChar(r) == 's' &&
                IOs.readChar(r) == 'v' &&
                IOs.readChar(r) == 'g'
        ) {
            r.reset();
            return SVGParser.parse(r);
        }
        throw new UnsupportedOperationException("Unsupported sprite format.");
    }

    @Deprecated
    public Sprite getSprite(final i4URI uri) throws IOException { return getSprite(styleResProvider.openResource(uri)); }
    public Sprite getSprite(final URI uri) throws IOException { return getSprite(styleResProvider.openResource(uri)); }
    public Sprite getSprite(final String uri) throws IOException { return getSprite(styleResProvider.openResource(uri)); }

    public void writeImage(final Image image, final String format, final OutputStream outputStream) throws IOException {
        throw new UnsupportedOperationException("Unsupported sprite format.");
    }

    public File getAppDataDir() { return null; }
    public File getLocalAppDataDir() { return null; }
    public File getAppDir() { return null; }

    public File getTmpDir() { return null; }
    public File getCacheDir() { return null; }

    public abstract @NotNull FrameworkWindow newWindow(final Window window);
    public PopupMenu newPopupMenu(final Component component) { return new ContextMenuBuilder(this); }
    public Dialog newDialog(final Window window) {
        return new Dialog() {
            final Window d = new Window();

            final Point dp8 = new NumberPointMultiplier(8, d.dp);
            final FrameworkWindow fw = newWindow(d);

            private final PointSet msgY = new PointSet(d.safeStartY), contentY = new PointSet(msgY);
            private final Point controlSY = new PPointAdd(contentY, dp8);
            private boolean hasControls;
            private final PointSet b1e = new PointSet(new PPointSubtract(d.safeEndX, dp8));
            private Component component = null;
            private Button pos = null, neg = null;
            private Label msg = null;
            private Runnable onCancel = null, onPos = null, onNeg = null;

            @Override
            public Dialog setTitle(final String title) {
                d.setTitle(title);
                return this;
            }

            @Override
            public Dialog setMessage(final String message) {
                if (msg == null) {
                    msg = new Label(message);
                    msg.setStartX(new PPointAdd(d.safeStartX, dp8));
                    msg.setStartY(new PPointAdd(d.safeStartY, dp8));
                    msg.setEndX(new PPointSubtract(d.safeEndX, dp8));
                    msg.setHeight(24, DP);
                    msgY.set(msg.endY);
                    d.add(msg);
                    return this;
                }
                msg.text = message;
                return this;
            }

            @Override
            public Dialog setContent(final Component component) {
                if (this.component != null)
                    d.remove(this.component);
                component.setStartX(new PPointAdd(d.safeStartX, dp8));
                component.setStartY(new PPointAdd(msgY, dp8));
                component.setEndX(new PPointSubtract(d.safeEndX, dp8));
                contentY.set(component.endY);
                d.add(this.component = component);
                return this;
            }

            @Override
            public Dialog setPositiveButton(final String name, final Runnable action) {
                this.onPos = action;
                if (pos == null) {
                    pos = new Button(name);
                    pos.setEndX(new PPointSubtract(d.safeEndX, dp8));
                    pos.setEndY(new PPointSubtract(d.safeEndY, dp8));
                    pos.setWidth(64, DP);
                    pos.setHeight(32, DP);
                    hasControls = true;
                    b1e.set(pos.startX);
                    pos.addEventListener(ActionEvent.class, e -> {
                        window.redirectFocus = null;
                        d.setVisible(false);
                        fw.dispose();
                        final Runnable onPos = this.onPos;
                        if (onPos != null)
                            onPos.run();
                    });
                    d.add(pos);
                    return this;
                }
                pos.setText(name);
                return this;
            }

            @Override
            public Dialog setNegativeButton(final String name, final Runnable action) {
                this.onNeg = action;
                if (neg == null) {
                    neg = new Button(name);
                    neg.setEndX(new PPointSubtract(b1e, dp8));
                    neg.setEndY(new PPointSubtract(d.safeEndY, dp8));
                    neg.setWidth(64, DP);
                    neg.setHeight(32, DP);
                    hasControls = true;
                    neg.addEventListener(ActionEvent.class, e -> {
                        window.redirectFocus = null;
                        d.setVisible(false);
                        fw.dispose();
                        final Runnable onNeg = this.onNeg;
                        if (onNeg != null)
                            onNeg.run();
                    });
                    d.add(neg);
                    return this;
                }
                neg.setText(name);
                return this;
            }

            @Override
            public Dialog setOnCancelListener(final Runnable action) {
                onCancel = action;
                return this;
            }

            @Override
            public Dialog show() {
                d.setWidth(400, DP);
                d.setHeight(hasControls ? new PPointAdd(new NumberPointMultiplier(40, window.dp), controlSY) : controlSY);
                d.addDirectEventListener(VisibleEvent.class, e -> {
                    if (e.value)
                        return;
                    window.redirectFocus = null;
                    fw.dispose();
                    final Runnable cancel = onCancel;
                    if (cancel != null)
                        cancel.run();
                });
                d.center();
                d.setVisible(true);
                window.redirectFocus = d;
                return this;
            }
        };
    }

    public FileChooser newFileChooser() { return new FileChooserFallback(this); }
    public FileChooser newFileChooser(final Window parent) {
        final FileChooser fc = newFileChooser();
        fc.setParent(parent);
        return fc;
    }
    public ContextMenuBuilder newContextMenu() { return new ContextMenuBuilder(this); }

    public void dispose() {}

    public String getClipboardText() { return null; }
    @Export
    public boolean setClipboardText(final CharSequence seq) { return false; }

    @Export
    public boolean isDev() { return IS_DEV; }

    public CompletableFuture<Bluetooth> getBluetooth(final Window window) {
        return CompletableFuture.completedFuture(null);
    }

    /*/// Don't wait for it in the main thread!
    /// Android doesn't allow it.
    public <T extends Capability> CompletableFuture<T> request(final Window window, final Class<T> permission) {
        return CompletableFuture.completedFuture(null);
    }*/

    @Export
    public boolean isMainThread() {
        return true;
    }

    @Export
    public abstract void runOnMainThread(final Runnable runnable);

    @Export
    public void mainThread() {
        if (!isMainThread())
            return;
        Thread.currentThread().setPriority(Thread.MAX_PRIORITY);
    }
}