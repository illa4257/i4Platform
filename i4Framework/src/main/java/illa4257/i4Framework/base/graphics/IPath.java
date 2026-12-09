package illa4257.i4Framework.base.graphics;

import static java.lang.Math.PI;

public interface IPath {
    float x();
    float y();

    void moveTo(final float x, final float y);
    void lineTo(final float x, final float y);
    void cubicTo(final float x1, final float y1, final float x2, final float y2, final float x, final float y);
    void quadTo(final float x1, final float y1, final float x, final float y);

    default void arcTo(double rx, double ry, double phi,
                       final boolean largeArcFlag, final boolean sweepFlag, final float x, final float y) {
        if (x == x() && y == y())
            return;
        if (rx == 0 || ry == 0) {
            lineTo(x, y);
            return;
        }

        rx = Math.abs(rx);
        ry = Math.abs(ry);

        double d1, d2, d3, d4, d5;
        phi = Math.toRadians(phi);

        d1 = (x() - x) / 2;
        d2 = (y() - y) / 2;

        final double
                sinPhi = Math.sin(phi), cosPhi = Math.cos(phi),
                x1o = cosPhi * d1 + sinPhi * d2, y1o = -sinPhi * d1 + cosPhi * d2;

        d1 = rx * rx;
        d2 = ry * ry;
        d3 = x1o * x1o;
        d4 = y1o * y1o;

        d5 = d3 / d1 + d4 / d2;
        if (d5 > 1) {
            d5 = Math.sqrt(d5);
            rx *= d5;
            ry *= d5;
            d1 = rx * rx;
            d2 = ry * ry;
        }

        d5 = Math.sqrt(
                (d1 * d2 - d1 * d4 - d2 * d3) /
                        (d1 * d4 + d2 * d3)
        );
        if (largeArcFlag == sweepFlag)
            d5 = -d5;

        final double
                cxo = d5 * (rx * y1o / ry), cyo = d5 * -(ry * x1o / rx),
                cx = cosPhi * cxo + -sinPhi * cyo + (x() + x) / 2, cy = sinPhi * cxo + cosPhi * cyo + (y() + y) / 2;

        d1 = (x1o - cxo) / rx;
        d2 = (y1o - cyo) / ry;
        d3 = (-x1o - cxo) / rx;
        d4 = (-y1o - cyo) / ry;
        d5 = vecAngle(d1, d2, d3, d4);
        if (sweepFlag) {
            if (d5 < 0)
                d5 += PI * 2;
        } else if (d5 > 0)
            d5 -= PI * 2;

        final int segments = Math.max(1, (int) Math.ceil(Math.abs(d5) / (PI / 2)));
        final double step = d5 / segments, alpha = (4d / 3) * Math.tan(step / 4);

        final double theta1 = vecAngle(1, 0, d1, d2);

        for (int i = 1; i <= segments; i++) {
            d2 = theta1 + i * step;
            d1 = d2 - step;

            final double sin0 = Math.sin(d1), cos0 = Math.cos(d1), sin1 = Math.sin(d2), cos1 = Math.cos(d2);
            d1 = rx * (cos0 - alpha * sin0);
            d2 = ry * (sin0 + alpha * cos0);
            d3 = rx * (cos1 + alpha * sin1);
            d4 = ry * (sin1 - alpha * cos1);

            final float
                    x1 = (float) (cosPhi * d1 - sinPhi * d2 + cx), y1 = (float) (sinPhi * d1 + cosPhi * d2 + cy),
                    x2 = (float) (cosPhi * d3 - sinPhi * d4 + cx), y2 = (float) (sinPhi * d3 + cosPhi * d4 + cy),
                    tx, ty;
            if (i == segments) {
                tx = x;
                ty = y;
            } else {
                d1 = rx * cos1;
                d2 = ry * sin1;
                tx = (float) (cosPhi * d1 - sinPhi * d2 + cx);
                ty = (float) (sinPhi * d1 + cosPhi * d2 + cy);
            }
            cubicTo(x1, y1, x2, y2, tx, ty);
        }
    }

    static double vecAngle(final double ux, final double uy, final double vx, final double vy) {
        final double a = Math.acos(Math.min(1, Math.max(-1,
                (ux * vx + uy * vy) /
                        (Math.hypot(ux, uy) * Math.hypot(vx, vy))
                )));
        return (ux * vy - uy * vx >= 0) ? a : -a;
    }

    void close();
}