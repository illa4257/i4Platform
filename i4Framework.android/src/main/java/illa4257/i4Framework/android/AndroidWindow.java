package illa4257.i4Framework.android;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.view.*;
import illa4257.i4Framework.base.Framework;
import illa4257.i4Framework.base.FrameworkWindow;
import illa4257.i4Framework.base.components.Component;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.base.events.components.ChangePointEvent;
import illa4257.i4Framework.base.events.components.StyleUpdateEvent;
import illa4257.i4Framework.base.events.components.VisibleEvent;
import illa4257.i4Framework.base.events.keyboard.KeyDownEvent;
import illa4257.i4Framework.base.events.keyboard.KeyPressEvent;
import illa4257.i4Framework.base.events.keyboard.KeyUpEvent;
import illa4257.i4Framework.base.events.mouse.*;
import illa4257.i4Framework.base.events.touchscreen.TouchDownEvent;
import illa4257.i4Framework.base.events.touchscreen.TouchMoveEvent;
import illa4257.i4Framework.base.events.touchscreen.TouchUpEvent;
import illa4257.i4Framework.base.points.Point;
import illa4257.i4Framework.base.points.numbers.NumberPoint;
import illa4257.i4Framework.base.points.numbers.NumberPointAdd;
import illa4257.i4Framework.base.points.numbers.NumberPointConstant;
import illa4257.i4Framework.base.res.Res;
import illa4257.i4Framework.base.styling.BaseTheme;
import illa4257.i4Utils.SyncVar;
import illa4257.i4Utils.logger.i4Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static illa4257.i4Framework.android.AndroidFramework.KEY_MAP;
import static illa4257.i4Framework.android.AndroidFramework.L;

public class AndroidWindow implements FrameworkWindow {
    public final AndroidFramework framework;
    public final SyncVar<Activity> activity = new SyncVar<>();
    public final Window window;
    public final AndroidView root;
    public final NumberPoint densityMultiplier = new NumberPoint();

    public AndroidWindow(final AndroidFramework framework) {
        this.framework = framework;
        window = new Window();
        root = new AndroidView(window, framework.context, false);
        init();
    }

    public AndroidWindow(final AndroidFramework framework, final Window window) {
        this.framework = framework;
        this.window = window != null ? window : new Window();
        root = new AndroidView(this.window, framework.context, false);
        init();
    }

    public void updateSafeZone(final WindowInsets insets) {
        final Insets rect = insets.getInsets(
                WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout()
        );

        window.safeStartX.set(new NumberPointConstant(rect.left));
        window.safeStartY.set(new NumberPointConstant(rect.top));
        window.safeEndX.set(new NumberPointConstant(root.getWidth() - rect.right));
        window.safeEndY.set(new NumberPointConstant(root.getHeight() - rect.bottom));
    }

    private volatile boolean isDark = false;

    protected void onThemeUpdate(final String theme, final BaseTheme baseTheme) {
        final Activity a = activity.get();
        if (a == null)
            return;
        final android.view.Window w = a.getWindow();
        final View d = w.getDecorView();
        d.post(() -> {
            isDark = baseTheme == BaseTheme.DARK;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                final WindowInsetsController controller = w.getInsetsController();
                if (controller != null) {
                    controller.setSystemBarsAppearance(
                            isDark ? 0 : WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    );
                    /*controller.setSystemBarsAppearance(
                            isDark ? 0 : WindowInsetsController.APPEARANCE_LIGHT_CAPTION_BARS |
                                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS |
                                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,

                            WindowInsetsController.APPEARANCE_LIGHT_CAPTION_BARS |
                                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS |
                                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    );*/
                }
            } else {
                //noinspection deprecation
                w.getDecorView().setSystemUiVisibility(
                        isDark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                );
            }
        });
    }

    private void init() {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            updateSafeZone(insets);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH)
                view.requestApplyInsets();
            else
                //noinspection deprecation
                view.requestFitSystemWindows();
            return WindowInsets.CONSUMED;
        });
        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            window.endX.set(new NumberPointAdd(root.getWidth(), null));
            window.endY.set(new NumberPointAdd(root.getHeight(), null));
            updateSafeZone(root.getRootWindowInsets());
            window.fire(new ChangePointEvent(window));
            window.repaint();
        });
        window.addDirectEventListener(VisibleEvent.class, e -> {
            if (e.value) {
                if (!window.frameworkWindow.compareAndSet(null, this))
                    return;
                window.link();
                framework.windows.add(this);
                new Thread(() -> {
                    try {
                        final Activity a = framework.getActivity();
                        if (a instanceof AndroidActivity)
                            ((AndroidActivity) a).frameworkWindow.set(this);
                        densityMultiplier.set(a.getResources().getDisplayMetrics().density * AndroidFramework.SCALE_FACTOR);
                        framework.invokeLater(() -> {
                            activity.set(a);
                            root.activity = a;
                            a.setContentView(root);
                            window.setSize(root.getWidth(), root.getHeight());
                            window.dp.set(densityMultiplier);
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
                                    //noinspection deprecation
                                    a.getWindow().setDecorFitsSystemWindows(false);
                                final WindowInsetsController controller = a.getWindow().getInsetsController();
                                if (controller != null)
                                    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                            } else {
                                //noinspection deprecation
                                a.getWindow().getDecorView().setSystemUiVisibility(
                                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                );
                                //noinspection deprecation
                                a.getWindow().setStatusBarColor(Color.TRANSPARENT);
                                //noinspection deprecation
                                a.getWindow().setNavigationBarColor(Color.TRANSPARENT);
                            }
                            framework.addThemeListener(this::onThemeUpdate);
                            onThemeUpdate(framework.getTheme(), framework.getBaseTheme());
                            window.fire(new StyleUpdateEvent(window));
                        });
                    } catch (final Exception ex) {
                        i4Logger.INSTANCE.log(ex);
                    }
                }).start();
            } else
                dispose();
        });
    }

    @Override public Framework getFramework() { return framework; }
    @Override public Window getWindow() { return window; }

    private final HashSet<Integer> heldKeys = new HashSet<>();
    public boolean onDispatch(final KeyEvent e) {
        final Component c = window.getFocusedComponent();
        if (c != null) {
            switch (e.getAction()) {
                case KeyEvent.ACTION_DOWN:
                    if (heldKeys.add(e.getKeyCode()))
                        c.fire(new KeyDownEvent(c, KEY_MAP.get(e.getKeyCode()), (char) e.getUnicodeChar()));
                    c.fire(new KeyPressEvent(c, KEY_MAP.get(e.getKeyCode()), (char) e.getUnicodeChar()));
                    break;
                case KeyEvent.ACTION_UP:
                    heldKeys.remove(e.getKeyCode());
                    c.fire(new KeyUpEvent(c, KEY_MAP.get(e.getKeyCode()), (char) e.getUnicodeChar()));
                    break;
                default:
                    c.fire(new KeyPressEvent(c, KEY_MAP.get(e.getKeyCode()), (char) e.getUnicodeChar()));
                    break;
            }
        }
        return true;
    }

    public boolean onDispatch(final MotionEvent e) {
        final int number = e.getPointerCount();
        final float[] pos = new float[2];
        for (int i = 0; i < number; i++) {
            final float gx = e.getX(i), gy = e.getY(i);
            final Component c = window.find(gx, gy, pos);
            if (c == null)
                continue;
            if (c.isFocusable())
                c.requestFocus();
            switch (e.getToolType(i)) {
                case MotionEvent.TOOL_TYPE_FINGER:
                    switch (e.getAction()) {
                        case MotionEvent.ACTION_MOVE:
                            c.fire(new TouchMoveEvent(c, gx, gy, pos[0], pos[1], true, e.getPointerId(i)));
                            break;
                        case MotionEvent.ACTION_DOWN:
                            c.fire(new TouchDownEvent(c, gx, gy, pos[0], pos[1], true, e.getPointerId(i)));
                            break;
                        case MotionEvent.ACTION_UP:
                            c.fire(new TouchUpEvent(c, gx, gy, pos[0], pos[1], true, e.getPointerId(i)));
                            break;
                        default:
                            L.w("Unknown action: " + e.getAction());
                            break;
                    }
                    break;
                case MotionEvent.TOOL_TYPE_MOUSE:
                    switch (e.getAction()) {
                        case MotionEvent.ACTION_MOVE:
                            c.fire(new MouseMoveEvent(c, gx, gy, pos[0], pos[1], true, e.getPointerId(i)));
                            break;
                        case MotionEvent.ACTION_DOWN:
                            c.fire(new MouseDownEvent(c, gx, gy, pos[0], pos[1], true, e.getPointerId(i), getMouseButton(e.getButtonState())));
                            break;
                        case MotionEvent.ACTION_UP:
                            c.fire(new MouseUpEvent(c, gx, gy, pos[0], pos[1], true, e.getPointerId(i), getMouseButton(e.getButtonState())));
                            break;
                        default:
                            L.w("Unknown action: " + e.getAction());
                            break;
                    }
                    break;
                default:
                    L.w("Unknown tool type " + e.getToolType(i));
                    break;
            }
        }
        return true;
    }

    public static MouseButton getMouseButton(final int btn) {
        switch (btn) {
            case MotionEvent.BUTTON_PRIMARY:
                return MouseButton.BUTTON0;
            case MotionEvent.BUTTON_SECONDARY:
                return MouseButton.BUTTON1;
            case MotionEvent.BUTTON_TERTIARY:
                return MouseButton.BUTTON2;
            default:
                L.w("Unknown button: " + btn);
                return MouseButton.UNKNOWN_BUTTON;
        }
    }

    @Override
    public Point getDensityMultiplier() {
        return densityMultiplier;
    }

    @Override
    public void dispose() {
        final Activity a = activity.getAndSet(null);
        if (a == null)
            return;
        framework.removeThemeListener(this::onThemeUpdate);
        framework.windows.remove(this);
        a.finishAndRemoveTask();
    }

    public final ConcurrentHashMap<Integer, Consumer<Boolean>> permissionRequests = new ConcurrentHashMap<>();
    public final ConcurrentHashMap<Integer, Consumer<List<Res>>> filePicker = new ConcurrentHashMap<>();

    public void onRequestPermissionsResult(final int requestCode, final int[] grantResults) {
        permissionRequests.remove(requestCode).accept(grantResults[0] == PackageManager.PERMISSION_GRANTED);
    }

    public void onActivityResult(int requestCode, int resultCode, Intent resultData) {
        if (resultData == null || resultCode != Activity.RESULT_OK) {
            filePicker.remove(requestCode).accept(null);
            return;
        }
        final ArrayList<Res> l = new ArrayList<>();
        if (resultData.getClipData() != null)
            for (int i = 0; i < resultData.getClipData().getItemCount(); i++)
                l.add(new UriRes(framework.context, resultData.getClipData().getItemAt(i).getUri()));
        else
            l.add(new UriRes(framework.context, resultData.getData()));
        filePicker.remove(requestCode).accept(l);
    }
}