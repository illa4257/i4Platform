package illa4257.i4Framework.base.graphics;

import illa4257.i4Framework.base.styling.PropIter;
import illa4257.i4Utils.math.Vector2;

import java.io.InputStream;
import java.util.function.Consumer;

public interface Context {
    PropIter getPropIter();
    void setPropIter(final PropIter pi);

    int getSaveCount();
    int save();
    void restore();
    void restoreToCount(final int count);

    Object cloneTransform();
    void setTransform(final Object transform);
    void transform(final Object transform);

    default Object font(final InputStream inputStream, final float sz) { return null; }
    default void blur(final boolean blur) {}
    default void antialiasing(final boolean antialiasing) {}
    default void setFont(final Object font) {}

    default Context apply(final Context config) {
        setPropIter(config.getPropIter());
        return this;
    }

    default void dispose() {}

    float charWidth(final char ch);
    Vector2 bounds(final String string);
    Vector2 bounds(final char[] string);

    Paint getPaint();
    void setPaint(final Paint paint);
    float getStrokeWidth();
    void setStrokeWidth(final float newWidth);
    boolean isStrokeWidthScaled();
    void setStrokeWidthScaled(final boolean enabled);
    void setClip(final Object path);
    void translate(final float x, final float y);
    void scale(final float x, final float y);
    void rotate(final float deg);
    void skew(final float x, final float y);

    default IPath newPath() { return new PathRecorder(); }

    default Object newRect(final float x, final float y, final float w, final float h) {
        final IPath p = newPath();
        p.moveTo(x, y);
        p.lineTo(x + w, y);
        p.lineTo(x + w, y + h);
        p.lineTo(x, y + h);
        p.close();
        return p;
    }

    default Object newRoundShape(final float x, final float y, final float w, final float h, final float borderRadius) {
        return newRoundShape(x, y, w, h, borderRadius, borderRadius, borderRadius, borderRadius, borderRadius, borderRadius, borderRadius, borderRadius);
    }

    public static final float
            angle = (float) (Math.PI / 4),
            a = (float) (1 - Math.cos(angle)),
            b = (float) Math.tan(angle),
            c = (float) (Math.sqrt(1 + b * b) - 1 + a),
            cv = (float) (4.0 / 3 * a * b / c),
            acv = (1 - cv) / 2;

    default Object newRoundShape(final float x, final float y, final float w, final float h,
                         final float topLeftArcWidth, final float topLeftArcHeight,
                         final float topRightArcWidth, final float topRightArcHeight,
                         final float bottomRightArcWidth, final float bottomRightArcHeight,
                         final float bottomLeftArcWidth, final float bottomLeftArcHeight) {
        final IPath p = newPath();

        p.moveTo(x, y + .5f * topLeftArcHeight);
        p.lineTo(x, y + h - .5f * bottomLeftArcHeight);
        p.cubicTo(
                x, y + h - acv * bottomLeftArcHeight,
                x + acv * bottomLeftArcWidth, y + h,
                x + .5f * bottomLeftArcWidth, y + h
        );
        p.lineTo(x + w - .5f * bottomRightArcWidth, y + h);
        p.cubicTo(
                x + w - acv * bottomRightArcWidth, y + h,
                x + w, y + h - acv * bottomRightArcHeight,
                x + w, y + h - .5f * bottomRightArcHeight
        );
        p.lineTo(x + w, y + .5f * topRightArcHeight);
        p.cubicTo(
                x + w, y + acv * topRightArcHeight,
                x + w - acv * topRightArcWidth, y,
                x + w - .5f * topRightArcWidth, y
        );
        p.lineTo(x + .5f * topLeftArcWidth, y);
        p.cubicTo(
                x + acv * topLeftArcWidth, y,
                x, y + acv * topLeftArcHeight,
                x, y + .5f * topLeftArcHeight
        );
        p.close();

        return p;
    }

    default void clipRect(final float x, final float y, final float w, final float h) {
        setClip(newRect(x, y, w, h));
    }

    void draw(final Object path);
    void fill(final Object path);

    void drawLine(final float x1, final float y1, final float x2, final float y2);

    void drawRect(final float x, final float y, final float w, final float h);
    void fillRect(final float x, final float y, final float w, final float h);
    void drawString(final String str, final float x, final float y);
    void drawString(final char[] str, final float x, final float y);

    default void drawSprite(final Sprite sprite, final float x, final float y) {
        if (sprite instanceof ContextRecorder) {
            final ContextRecorder img = (ContextRecorder) sprite;
            final Paint p = getPaint();
            final float t = getStrokeWidth();
            final boolean strokeWidthScaled = isStrokeWidthScaled();
            final int root = save();
            translate(x, y);
            img.applyTo(this);
            restoreToCount(root);
            setPaint(p);
            setStrokeWidth(t);
            setStrokeWidthScaled(strokeWidthScaled);
            return;
        }
        throw new RuntimeException(sprite.getClass().getName() + " is not supported");
    }

    default void drawSprite(final Sprite sprite, final float x, final float y, final float width, final float height) {
        if (sprite instanceof ContextRecorder) {
            final ContextRecorder img = (ContextRecorder) sprite;
            final Paint p = getPaint();
            final float t = getStrokeWidth();
            final boolean strokeWidthScaled = isStrokeWidthScaled();
            final int root = save();
            translate(x, y);
            scale(width / img.getWidth(), height / img.getHeight());
            img.applyTo(this);
            restoreToCount(root);
            setPaint(p);
            setStrokeWidth(t);
            setStrokeWidthScaled(strokeWidthScaled);
            return;
        }
        throw new RuntimeException(sprite.getClass().getName() + " is not supported");
    }

    default void with(final Consumer<Context> runnable) {
        runnable.accept(this);
    }
}