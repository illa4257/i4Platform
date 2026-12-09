package illa4257.i4Framework.lwjgl3.sdl;

import illa4257.i4Framework.base.Framework;
import illa4257.i4Framework.base.FrameworkWindow;
import illa4257.i4Framework.base.components.Window;
import illa4257.i4Framework.base.events.Event;
import illa4257.i4Framework.base.events.EventListener;
import illa4257.i4Framework.base.events.components.ChangePointEvent;
import illa4257.i4Framework.base.events.components.VisibleEvent;

import static org.lwjgl.sdl.SDLError.SDL_GetError;
import static org.lwjgl.sdl.SDLVideo.*;

public class SDLWindow implements FrameworkWindow {
    public final SDLFramework framework;
    public final Window window;

    public final long id;
    private final EventListener<? extends Event>[] directListeners, listeners;

    public SDLWindow(final SDLFramework framework, final Window window) {
        this.framework = framework;
        final Window w = window != null ? window : new Window();
        this.window = w;

        long flags = 0;
        if (!w.isVisible())
            flags = SDL_WINDOW_HIDDEN;
        id = SDL_CreateWindow(w.getTitle(), w.width.calcInt(), w.height.calcInt(),
                SDL_WINDOW_OPENGL |
                SDL_WINDOW_RESIZABLE |
                SDL_WINDOW_HIGH_PIXEL_DENSITY |
                flags
        );
        if (id == 0)
            throw new RuntimeException("Failed to create OpenGL context: " + SDL_GetError());

        w.frameworkWindow.set(this);
        w.link();

        directListeners = new EventListener[] {
                w.addDirectEventListener(VisibleEvent.class, e -> {
                    if (e.value)
                        SDL_ShowWindow(id);
                    else
                        SDL_HideWindow(id);
                }),
                w.addDirectEventListener(ChangePointEvent.class,
                e -> {
                    if (e.component != w || e.isSystem)
                        return;
                    framework.runOnMainThread(
                            () -> SDL_SetWindowSize(id, w.width.calcInt(), w.height.calcInt()));
                })
        };
        listeners = new EventListener[] {

        };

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

    @Override
    public void dispose() {
        window.unlink();
        window.frameworkWindow.compareAndSet(this, null);
        SDL_DestroyWindow(id);
    }
}
