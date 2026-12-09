package illa4257.i4Framework.lwjgl3.glfw;

import illa4257.i4Framework.base.Framework;
import illa4257.i4Framework.base.FrameworkWindow;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.base.events.Event;
import illa4257.i4Framework.base.events.EventListener;
import illa4257.i4Framework.base.events.components.ChangePointEvent;
import illa4257.i4Framework.base.events.components.VisibleEvent;
import illa4257.i4Framework.lwjgl3.GL11Context;
import illa4257.i4Utils.Str;
import org.lwjgl.system.Callback;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class GLFWWindow implements FrameworkWindow {
    public final GLFWFramework framework;
    public final Window window;

    public final long id;
    private final EventListener<? extends Event>[] directListeners, listeners;

    private final Callback refreshCallback, resizeCallback;

    public GLFWWindow(final GLFWFramework framework, final Window window) {
        this.framework = framework;
        final Window w = window != null ? window : new Window();
        this.window = w;

        id = glfwCreateWindow(Math.max(w.width.calcInt(), 1), Math.max(w.height.calcInt(), 1), Str.or(w.getTitle(), ""), NULL, GLFWFramework.shared);
        if (id == 0)
            throw new RuntimeException("Failed to create GLFW window.");
        if (w.isVisible())
            glfwShowWindow(id);

        w.frameworkWindow.set(this);
        w.link();

        directListeners = new EventListener[] {
                w.addDirectEventListener(VisibleEvent.class, e -> {
                    if (e.value)
                        glfwShowWindow(id);
                    else
                        glfwHideWindow(id);
                }),
                w.addDirectEventListener(ChangePointEvent.class,
                e -> {
                    if (e.component != w || e.isSystem)
                        return;
                    framework.runOnMainThread(
                            () -> glfwSetWindowSize(id, w.width.calcInt(), w.height.calcInt()));
                })
        };
        listeners = new EventListener[] {

        };

        refreshCallback = glfwSetWindowRefreshCallback(id, handle -> {
            glfwMakeContextCurrent(id);
            try (final MemoryStack stack = MemoryStack.stackPush()) {
                final IntBuffer bw = stack.mallocInt(1), bh = stack.mallocInt(1);
                glfwGetFramebufferSize(id, bw, bh);
                final int sw = bw.get(0), sh = bh.get(0);
                glViewport(0, 0, sw, sh);
                this.window.setSize(sw, sh, true);
                this.window.invokeAll();

                glLoadIdentity();
                glClearColor(0, 0, 0, 1);
                glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
                glTranslatef(-1, 1, 0);
                glScalef(2f / sw, -2f / sh, 1);

                final GL11Context ctx = new GL11Context();
                this.window.paint(ctx);
                this.window.paintComponents(ctx);
                glfwSwapBuffers(id);
            }
        });

        resizeCallback = glfwSetFramebufferSizeCallback(id, (handle, sw, sh) -> {
            if (sw <= 0 || sh <= 0)
                return;
            glfwMakeContextCurrent(id);
            glViewport(0, 0, sw, sh);
            this.window.setSize(sw, sh, true);
        });

        framework.addWindow(this);
    }

    @Override
    public Framework getFramework() {
        return framework;
    }

    @Override
    public Window getWindow() {
        return window;
    }

    public long getId() {
        return id;
    }

    private boolean closed = false;

    @Override
    public synchronized void dispose() {
        if (closed)
            return;
        closed = true;
        framework.removeWindow(this);
        window.unlink();
        window.frameworkWindow.compareAndSet(this, null);
        glfwDestroyWindow(id);
    }
}
