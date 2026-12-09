package illa4257.i4Framework.desktop.awt;

import illa4257.i4Framework.base.graphics.IPath;

import java.awt.geom.Path2D;

public class AWTPath implements IPath {
    public final Path2D.Float path = new Path2D.Float();
    private boolean started = false;
    private float x, y, startX, startY;

    private void ensureStarted() {
        if (started)
            return;
        moveTo(0, 0);
    }

    @Override public float x() { return x; }
    @Override public float y() { return y; }

    @Override
    public void moveTo(final float x, final float y) {
        started = true;
        path.moveTo(startX = this.x = x, startY = this.y = y);
    }

    @Override
    public void lineTo(final float x, final float y) {
        ensureStarted();
        path.lineTo(this.x = x, this.y = y);
    }

    @Override
    public void cubicTo(final float x1, final float y1, final float x2, final float y2, final float x, final float y) {
        ensureStarted();
        path.curveTo(x1, y1, x2, y2, this.x = x, this.y = y);
    }

    @Override
    public void quadTo(final float x1, final float y1, final float x, final float y) {
        ensureStarted();
        path.quadTo(x1, y1, this.x = x, this.y = y);
    }

    @Override
    public void close() {
        ensureStarted();
        path.closePath();
        x = startX;
        y = startY;
    }
}