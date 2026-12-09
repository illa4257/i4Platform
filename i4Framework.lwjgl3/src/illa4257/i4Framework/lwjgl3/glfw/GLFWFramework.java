package illa4257.i4Framework.lwjgl3.glfw;

import illa4257.i4Framework.base.FrameworkWindow;
import illa4257.i4Framework.base.components.Component;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.base.events.Event;
import illa4257.i4Framework.desktop.DesktopFramework;
import illa4257.i4Framework.lwjgl3.GL11Context;
import illa4257.i4Utils.annotations.NotNull;
import illa4257.i4Utils.logger.i4Logger;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class GLFWFramework extends DesktopFramework {
    public static final i4Logger L = new i4Logger("GLFW").registerHandler(i4Logger.INSTANCE);
    public final ConcurrentHashMap<Long, GLFWWindow> windows = new ConcurrentHashMap<>();

    public static final Object locker = new Object();
    public static volatile boolean init = false;
    public static long shared;

    private static void init() {
        if (init)
            return;
        synchronized (locker) {
            if (init)
                return;
            GLFWErrorCallback.create(new GLFWErrorCallback() {
                @Override
                public void invoke(final int error, final long description) {
                    L.e("Code: " + error + ", description = " + getDescription(description));
                }
            }).set();
            //GLFWErrorCallback.createPrint(System.err).set();
            if (!glfwInit())
                throw new IllegalStateException("Failed to initialize GLFW");
            glfwDefaultWindowHints();
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 1);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 1);
            glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
            glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
            glfwWindowHint(GLFW_DOUBLEBUFFER, GLFW_TRUE);
            glfwWindowHint(GLFW_DEPTH_BITS, 24);
            //glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

            shared = glfwCreateWindow(1, 1, "", NULL, NULL);
            if (shared == NULL)
                throw new RuntimeException("Failed to create OpenGL context");

            glfwMakeContextCurrent(shared);
            GL.createCapabilities();

            init = true;
        }
    }

    private final ConcurrentLinkedQueue<Runnable> mainThreadQueue = new ConcurrentLinkedQueue<>();

    public GLFWFramework(String appName) {
        super(appName);
        init();
    }

    public void addWindow(final GLFWWindow window) {
        windows.put(window.id, window);
    }

    public void removeWindow(final GLFWWindow window) {
        windows.remove(window.id);
    }

    @Override
    public void fireAllWindows(final Function<Window, Event> event) {
        for (final GLFWWindow w : windows.values())
            w.window.fire(event.apply(w.window));
    }

    private Thread mainThread = null;

    @Override
    public boolean isUIThread(Component component) {
        return Thread.currentThread() == mainThread;
    }

    @Override
    public void invokeLater(final Runnable runnable) {
        if (isMainThread())
            runnable.run();
        else
            mainThreadQueue.offer(runnable);
    }

    @Override
    public @NotNull FrameworkWindow newWindow(final Window window) {
        return new GLFWWindow(this, window);
    }

    @Override
    public boolean isMainThread() {
        return Thread.currentThread() == mainThread;
    }

    @Override
    public void runOnMainThread(final Runnable runnable) {
        if (isMainThread())
            runnable.run();
        else
            mainThreadQueue.offer(runnable);
    }

    @Override
    public void mainThread() {
        mainThread = Thread.currentThread();
        super.mainThread();
        boolean running = true;
        while (running) {
            for (final GLFWWindow w : windows.values())
                if (glfwWindowShouldClose(w.id)) {
                    w.dispose();
                    continue;
                }
            glfwPollEvents();
            for (final GLFWWindow w : windows.values()) {
                w.window.invokeAll();
                glfwMakeContextCurrent(w.id);
                glLoadIdentity();
                glClearColor(0, 0, 0, 1);
                glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
                glTranslatef(-1, 1, 0);
                glScalef(2 / w.window.width.calcFloat(), -2 / w.window.height.calcFloat(), 1);

                final GL11Context ctx = new GL11Context();
                w.window.paint(ctx);
                w.window.paintComponents(ctx);
                glfwSwapBuffers(w.id);
            }
            LockSupport.parkNanos(16_000_000L);
        }
        for (final GLFWWindow w : windows.values())
            w.dispose();
    }
}