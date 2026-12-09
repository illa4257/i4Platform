package illa4257.i4Framework.base.utils;

import illa4257.i4Framework.base.graphics.IPath;

public class SVGPathParser {
    private final StringBuilder buf;
    private IPath path;
    private char op;
    private byte stack;
    private boolean ctrlCubic, ctrlQuad;
    private float ctrlX, ctrlY, n1, n2, n3, n4, n5, n6;
    private boolean b1, b2;

    public SVGPathParser(final StringBuilder buffer) {
        this.buf = buffer;
    }

    public void reset(final IPath path) {
        this.path = path;
        op = ' ';
        stack = 0;
        ctrlQuad = ctrlCubic = false;
    }

    private void noCtrl() {
        ctrlCubic = false;
        ctrlQuad = false;
    }

    private void push() {
        if (buf.charAt(buf.length() - 1) == '.')
            buf.append('0');
        final float n = Float.parseFloat(buf.toString());
        buf.setLength(0);
        if (stack > 4 && (op == 'A' || op == 'a')) {
            switch (stack++) {
                case 5:
                    n4 = n;
                    break;
                case 6:
                    n5 = n;
                    if (op == 'a') {
                        n4 += path.x();
                        n5 += path.y();
                    }
                    path.arcTo(n1, n2, n3, b1, b2, n4, n5);
                    noCtrl();
                    stack = 0;
                    break;
                default:
                    throw new RuntimeException("Stack Overflow with op " + op);
            }
            return;
        }
        switch (stack++) {
            case 0:
                n1 = n;
                switch (op) {
                    case 'H':
                        path.lineTo(n1, path.y());
                        break;
                    case 'h':
                        path.lineTo(path.x() + n1, path.y());
                        break;
                    case 'V':
                        path.lineTo(path.x(), n1);
                        break;
                    case 'v':
                        path.lineTo(path.x(), path.y() + n1);
                        break;
                    default:
                        return;
                }
                noCtrl();
                stack = 0;
                break;
            case 1:
                n2 = n;
                switch (op) {
                    case 'M':
                        noCtrl();
                        path.moveTo(n1, n2);
                        op = 'L';
                        break;
                    case 'm':
                        noCtrl();
                        path.moveTo(path.x() + n1, path.y() + n2);
                        op = 'l';
                        break;
                    case 'L':
                        noCtrl();
                        path.lineTo(n1, n2);
                        break;
                    case 'l':
                        noCtrl();
                        path.lineTo(path.x() + n1, path.y() + n2);
                        break;
                    case 'T': {
                        final float x1, y1;
                        if (ctrlQuad) {
                            x1 = path.x() * 2 - ctrlX;
                            y1 = path.y() * 2 - ctrlY;
                        } else {
                            x1 = path.x();
                            y1 = path.y();
                            ctrlCubic = false;
                            ctrlQuad = true;
                        }
                        path.quadTo(ctrlX = x1, ctrlY = y1, n1, n2);
                        break;
                    }
                    case 't': {
                        final float x1, y1;
                        if (ctrlQuad) {
                            x1 = path.x() * 2 - ctrlX;
                            y1 = path.y() * 2 - ctrlY;
                        } else {
                            x1 = path.x();
                            y1 = path.y();
                            ctrlCubic = false;
                            ctrlQuad = true;
                        }
                        path.quadTo(ctrlX = x1, ctrlY = y1, path.x() + n1, path.y() + n2);
                        break;
                    }
                    default:
                        return;
                }
                stack = 0;
                break;
            case 2:
                n3 = n;
                break;
            case 3:
                n4 = n;
                switch (op) {
                    case 'A':
                    case 'a':
                        throw new RuntimeException("Expected flag.");
                    case 'S': {
                        final float x1, y1;
                        if (ctrlCubic) {
                            x1 = path.x() * 2 - ctrlX;
                            y1 = path.y() * 2 - ctrlY;
                        } else {
                            ctrlCubic = true;
                            ctrlQuad = false;
                            x1 = path.x();
                            y1 = path.y();
                        }
                        path.cubicTo(
                                x1, y1,
                                ctrlX = n1, ctrlY = n2,
                                n3, n4
                        );
                        break;
                    }
                    case 's': {
                        final float x1, y1;
                        if (ctrlCubic) {
                            x1 = path.x() * 2 - ctrlX;
                            y1 = path.y() * 2 - ctrlY;
                        } else {
                            ctrlCubic = true;
                            ctrlQuad = false;
                            x1 = path.x();
                            y1 = path.y();
                        }
                        path.cubicTo(
                                x1, y1,
                                ctrlX = path.x() + n1, ctrlY = path.y() + n2,
                                path.x() + n3, path.y() + n4
                        );
                        break;
                    }
                    case 'Q':
                        ctrlQuad = true;
                        ctrlCubic = false;
                        path.quadTo(ctrlX = n1, ctrlY = n2, n3, n4);
                        break;
                    case 'q':
                        ctrlQuad = true;
                        ctrlCubic = false;
                        path.quadTo(
                                ctrlX = path.x() + n1, ctrlY = path.y() + n2,
                                path.x() + n3, path.y() + n4);
                        break;
                    default:
                        return;
                }
                stack = 0;
                break;
            case 4:
                n5 = n;
                switch (op) {
                    case 'A':
                    case 'a':
                        throw new RuntimeException("Expected flag.");
                }
                break;
            case 5:
                n6 = n;
                switch (op) {
                    case 'C':
                        ctrlCubic = true;
                        ctrlQuad = false;
                        ctrlX = n3;
                        ctrlY = n4;
                        path.cubicTo(n1, n2, n3, n4, n5, n6);
                        break;
                    case 'c':
                        ctrlCubic = true;
                        ctrlQuad = false;
                        ctrlX = path.x() + n3;
                        ctrlY = path.y() + n4;
                        path.cubicTo(
                                path.x() + n1, path.y() + n2,
                                ctrlX, ctrlY,
                                path.x() + n5, path.y() + n6
                        );
                        break;
                    default:
                        return;
                }
                stack = 0;
                break;
            default:
                throw new RuntimeException("Stack Overflow with op " + op);
        }
    }

    public void feed(final char ch) {
        switch (ch) {
            case ' ':
            case '\t':
            case ',':
            case '\n':
            case '\r':
                if (buf.length() == 0)
                    break;
                if (op == ' ')
                    throw new RuntimeException("Invalid state for numbers");
                push();
                break;
            case '.':
                if (op == ' ')
                    throw new RuntimeException("Invalid state for numbers");
                if (buf.indexOf(".") != -1)
                    push();
                buf.append('.');
                break;
            case '-':
                if (op == ' ')
                    throw new RuntimeException("Invalid state for numbers");
                if (buf.length() != 0) {
                    final char l = buf.charAt(buf.length() - 1);
                    if (l != 'E' && l != 'e')
                        push();
                }
                buf.append('-');
                break;
            case '+':
                if (op == ' ')
                    throw new RuntimeException("Invalid state for numbers");
                if (buf.length() == 0)
                    break;
                final char l = buf.charAt(buf.length() - 1);
                if (l != 'E' && l != 'e')
                    push();
                break;
            case '0':
            case '1':
                if ((op == 'A' || op == 'a') && buf.length() == 0) {
                    if (stack == 3) {
                        b1 = ch == '1';
                        stack++;
                        break;
                    } else if (stack == 4) {
                        b2 = ch == '1';
                        stack++;
                        break;
                    }
                }
            case '2':
            case '3':
            case '4':
            case '5':
            case '6':
            case '7':
            case '8':
            case '9':
            case 'E':
            case 'e':
                if (op == ' ')
                    throw new RuntimeException("Invalid state for numbers");
                buf.append(ch);
                break;
            case 'Z':
            case 'z':
                if (buf.length() > 0)
                    push();
                if (stack > 0)
                    throw new RuntimeException("There's still something left " + op + " " + stack);
                path.close();
                ctrlCubic = ctrlQuad = false;
                op = ' ';
                break;
            case 'H':
            case 'h':
            case 'V':
            case 'v':
            case 'L':
            case 'l':
            case 'T':
            case 't':
            case 'M':
            case 'm':
            case 'C':
            case 'c':
            case 'S':
            case 's':
            case 'Q':
            case 'q':
            case 'A':
            case 'a':
                if (buf.length() > 0)
                    push();
                if (stack > 0)
                    throw new RuntimeException("There's still something left " + op + " " + stack);
                op = ch;
                break;
            default:
                throw new RuntimeException("Unknown char " + ch);
        }
    }

    public void end() {
        if (buf.length() > 0)
            push();
        if (stack > 0)
            throw new RuntimeException("Something was left " + op + " " + stack);
    }
}