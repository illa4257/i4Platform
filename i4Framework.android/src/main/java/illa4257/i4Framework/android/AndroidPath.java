package illa4257.i4Framework.android;

import android.graphics.Path;
import illa4257.i4Framework.base.graphics.IPath;

public class AndroidPath implements IPath {
    public final Path path = new Path();
    private float x = 0, y = 0, startX = 0, startY = 0;

    @Override
    public float x() {
        return x;
    }

    @Override
    public float y() {
        return y;
    }

    @Override
    public void moveTo(float x, float y) {
        path.moveTo(startX = this.x = x, startY = this.y = y);
    }

    @Override
    public void lineTo(float x, float y) {
        path.lineTo(this.x = x, this.y = y);
    }

    @Override
    public void cubicTo(final float x1, final float y1, final float x2, final float y2, final float x, final float y) {
        path.cubicTo(x1, y1, x2, y2, this.x = x, this.y = y);
    }

    @Override
    public void quadTo(final float x1, final float y1, final float x, final float y) {
        path.quadTo(x1, y1, this.x = x, this.y = y);
    }

    @Override
    public void close() {
        path.close();
        x = startX;
        y = startY;
    }
}
