package illa4257.i4Framework.lwjgl3;

import illa4257.i4Framework.base.graphics.Color;
import illa4257.i4Framework.base.graphics.Context;
import illa4257.i4Framework.base.graphics.Paint;
import illa4257.i4Framework.base.graphics.Sprite;
import illa4257.i4Framework.base.styling.PropIter;
import illa4257.i4Utils.math.Vector2;

import static org.lwjgl.opengl.GL11.*;

public class GL11Context implements Context {
    private PropIter propIter = null;
    private Paint paint = Color.BLACK;

    public GL11Context() {
        glColor4f(0, 0, 0, 1);
    }

    @Override
    public PropIter getPropIter() {
        return propIter;
    }

    @Override
    public void setPropIter(final PropIter pi) {
        propIter = pi;
    }

    private class State {

    }

    private int s = 1;

    @Override
    public int getSaveCount() {
        return s;
    }

    @Override
    public int save() {
        glPushMatrix();
        return s++;
    }

    @Override
    public void restore() {
        glPopMatrix();
        s--;
    }

    @Override
    public void restoreToCount(int count) {
        if (count < 1)
            throw new RuntimeException("Count is lower than 1");
        if (count > s)
            throw new RuntimeException("Count is higher than the save count");
        while (count < s) {
            glPopMatrix();
            s--;
        }
    }

    @Override
    public Object cloneTransform() {
        return null;
    }

    @Override
    public void setTransform(final Object transform) {

    }

    @Override
    public void transform(final Object transform) {

    }

    @Override
    public float charWidth(char ch) {
        return 0;
    }

    @Override
    public Vector2 bounds(String string) {
        return new Vector2(1, 1);
    }

    @Override
    public Vector2 bounds(char[] string) {
        return new Vector2(1, 1);
    }

    @Override
    public Paint getPaint() {
        return paint;
    }

    @Override
    public void setPaint(final Paint paint) {
        this.paint = paint;
        if (paint instanceof Color) {
            final Color c = (Color) paint;
            glColor4f(c.red, c.green, c.blue, c.alpha);
        } else
            throw new RuntimeException("Unknown paint " + paint);
    }

    private float strokeWidth = 1;

    @Override
    public float getStrokeWidth() {
        return strokeWidth;
    }

    @Override
    public void setStrokeWidth(final float newWidth) {
        this.strokeWidth = newWidth;
        glLineWidth(newWidth);
    }

    @Override
    public boolean isStrokeWidthScaled() {
        return false;
    }

    @Override
    public void setStrokeWidthScaled(boolean enabled) {

    }

    @Override
    public void setClip(Object path) {

    }

    @Override
    public void translate(final float x, final float y) {
        glTranslatef(x, y, 0);
    }

    @Override
    public void scale(final float x, final float y) {
        glScalef(x, y, 1);
    }

    @Override
    public void rotate(float deg) {
        glRotatef(deg, 0, 0, 1);
    }

    @Override
    public void skew(float x, float y) {

    }

    @Override
    public void draw(final Object path) {

    }

    @Override
    public void fill(final Object path) {

    }

    @Override
    public void drawLine(float x1, float y1, float x2, float y2) {
        glBegin(GL_LINE);
        glVertex2f(x1, y1);
        glVertex2f(x2, y2);
        glEnd();
    }

    @Override
    public void drawRect(float x, float y, float w, float h) {
        glBegin(GL_LINE);
        glVertex2f(x, y);
        glVertex2f(x + w, y);
        glVertex2f(x + w, y + h);
        glVertex2f(x, y + h);
        glEnd();
    }

    @Override
    public void fillRect(float x, float y, float w, float h) {
        glBegin(GL_QUADS);
        glVertex2f(x, y);
        glVertex2f(x + w, y);
        glVertex2f(x + w, y + h);
        glVertex2f(x, y + h);
        glEnd();
    }

    @Override
    public void drawString(String str, float x, float y) {

    }

    @Override
    public void drawString(char[] str, float x, float y) {

    }

    @Override
    public void drawSprite(final Sprite sprite, final float x, final float y) {

    }

    @Override
    public void drawSprite(final Sprite sprite, final float x, final float y, final float width, final float height) {

    }
}
