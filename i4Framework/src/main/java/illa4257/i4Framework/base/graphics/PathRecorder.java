package illa4257.i4Framework.base.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class PathRecorder implements IPath {
    private float x, y, startX = 0, startY = 0;
    public final List<Consumer<IPath>> actions = new ArrayList<>();

    public void applyTo(final IPath path) {
        for (final Consumer<IPath> action : actions)
            action.accept(path);
    }

    @Override
    public float x() {
        return x;
    }

    @Override
    public float y() {
        return y;
    }

    @Override
    public void moveTo(final float x, final float y) {
        startX = this.x = x;
        startY = this.y = y;
        actions.add(p -> p.moveTo(x, y));
    }

    @Override
    public void lineTo(float x, float y) {
        this.x = x;
        this.y = y;
        actions.add(p -> p.lineTo(x, y));
    }

    @Override
    public void cubicTo(float x1, float y1, float x2, float y2, float x, float y) {
        this.x = x;
        this.y = y;
        actions.add(p -> p.cubicTo(x1, y1, x2, y2, x, y));
    }

    @Override
    public void quadTo(float x1, float y1, float x, float y) {
        this.x = x;
        this.y = y;
        actions.add(p -> p.quadTo(x1, y1, x, y));
    }

    @Override
    public void close() {
        actions.add(IPath::close);
        x = startX;
        y = startY;
    }
}
