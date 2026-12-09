package illa4257.i4Framework.lwjgl3.sdl;

import illa4257.i4Framework.base.FrameworkWindow;
import illa4257.i4Framework.base.components.Component;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.base.events.Event;
import illa4257.i4Framework.desktop.DesktopFramework;
import illa4257.i4Framework.lwjgl3.GL11Context;
import illa4257.i4Utils.annotations.NotNull;
import illa4257.i4Utils.logger.i4Logger;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.sdl.SDL_Event;

import java.nio.IntBuffer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.sdl.SDLError.SDL_GetError;
import static org.lwjgl.sdl.SDLEvents.*;
import static org.lwjgl.sdl.SDLInit.*;
import static org.lwjgl.sdl.SDLVideo.*;

public class SDLFramework extends DesktopFramework {
    public static final i4Logger L = new i4Logger("SDL").registerHandler(i4Logger.INSTANCE);
    public final ConcurrentHashMap<Long, SDLWindow> windows = new ConcurrentHashMap<>();

    public static final Object locker = new Object();
    public static volatile boolean init = false;
    public static long windowId, context;

    private static void init() {
        if (init)
            return;
        synchronized (locker) {
            if (init)
                return;
            if (!SDL_Init(SDL_INIT_VIDEO))
                throw new IllegalStateException("Failed to initialize SDL3: " + SDL_GetError());
            SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 1);
            SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 1);
            //SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_CORE);

            SDL_GL_SetAttribute(SDL_GL_DOUBLEBUFFER, 1);
            SDL_GL_SetAttribute(SDL_GL_DEPTH_SIZE, 24);

            windowId = SDL_CreateWindow("", 1, 1,
                    SDL_WINDOW_OPENGL |
                        SDL_WINDOW_HIGH_PIXEL_DENSITY |
                        SDL_WINDOW_HIDDEN
            );
            if (windowId == 0)
                throw new RuntimeException("Failed to create OpenGL context: " + SDL_GetError());

            context = SDL_GL_CreateContext(windowId);
            if (context == 0) {
                final String err = SDL_GetError();
                SDL_DestroyWindow(windowId);
                throw new RuntimeException("Failed to create OpenGL context: " + err);
            }

            SDL_GL_MakeCurrent(windowId, context);
            GL.createCapabilities();

            init = true;
        }
    }

    public SDLFramework(String appName) {
        super(appName);
        init();
    }

    public void addWindow(final SDLWindow window) {
        windows.put(window.id, window);
    }

    @Override
    public void fireAllWindows(final Function<Window, Event> event) {
        for (final SDLWindow w : windows.values())
            w.window.fire(event.apply(w.window));
    }

    @Override
    public boolean isUIThread(Component component) {
        return SDL_IsMainThread();
    }

    @Override
    public void invokeLater(final Runnable runnable) {
        SDL_RunOnMainThread(ignored -> runnable.run(), 0, false);
    }

    @Override
    public @NotNull FrameworkWindow newWindow(final Window window) {
        return new SDLWindow(this, window);
    }

    @Override
    public boolean isMainThread() {
        return SDL_IsMainThread();
    }

    @Override
    public void runOnMainThread(final Runnable runnable) {
        SDL_RunOnMainThread(ignored -> runnable.run(), 0L, false);
    }

    @Override
    public void mainThread() {
        if (!isMainThread())
            return;
        super.mainThread();
        SDL_AddEventWatch((u, eventPointer) -> {
            final SDL_Event event = SDL_Event.create(eventPointer);
            if (event.type() == SDL_EVENT_WINDOW_EXPOSED) {
                final SDLWindow w = windows.get(SDL_GetWindowFromEvent(event));
                SDL_GL_MakeCurrent(w.id, context);

                final IntBuffer width = BufferUtils.createIntBuffer(1), height = BufferUtils.createIntBuffer(1);
                SDL_GetWindowSizeInPixels(w.id, width, height);
                glViewport(0, 0, width.get(0), height.get(0));
                w.window.setSize(width.get(0), height.get(0), true);
                w.window.invokeAll();

                glLoadIdentity();
                glClearColor(0, 0, 0, 1);
                glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
                glTranslatef(-1, 1, 0);
                glScalef(2f / width.get(0), -2f / height.get(0), 1);

                final GL11Context ctx = new GL11Context();
                w.window.paint(ctx);
                w.window.paintComponents(ctx);

                SDL_GL_SwapWindow(w.id);
            }
            return true;
        }, 0);

        boolean running = true;
        try (final SDL_Event event = SDL_Event.calloc()) {
            while (running) {
                while (SDL_PollEvent(event))
                    switch (event.type()) {
                        case SDL_EVENT_QUIT:
                            running = false;
                            break;
                        case SDL_EVENT_WINDOW_RESIZED:
                            final SDLWindow w = windows.get(SDL_GetWindowFromEvent(event));
                            final int newWidth = event.window().data1(), newHeight = event.window().data2();
                            SDL_GL_MakeCurrent(w.id, context);
                            glViewport(0, 0, newWidth, newHeight);
                            w.window.setSize(newWidth, newHeight, true);
                            break;
                        case SDL_EVENT_WINDOW_EXPOSED:
                            break;
                        default:
                            L.w("Unknown event type " + event.type());
                            break;
                    }
                for (final SDLWindow w : windows.values()) {
                    w.window.invokeAll();
                    SDL_GL_MakeCurrent(w.id, context);
                    glLoadIdentity();
                    glClearColor(0, 0, 0, 1);
                    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
                    glTranslatef(-1, 1, 0);
                    glScalef(2 / w.window.width.calcFloat(), -2 / w.window.height.calcFloat(), 1);

                    final GL11Context ctx = new GL11Context();
                    w.window.paint(ctx);
                    w.window.paintComponents(ctx);
                    SDL_GL_SwapWindow(w.id);
                }
                LockSupport.parkNanos(16_000_000L);
            }
            for (final SDLWindow w : windows.values())
                w.dispose();
        }
    }
}