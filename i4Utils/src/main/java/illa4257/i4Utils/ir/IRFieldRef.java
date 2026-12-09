package illa4257.i4Utils.ir;

import java.util.Objects;

public class IRFieldRef {
    public String cls = null, name = null;
    public IRType type = null;

    public IRFieldRef() {}

    public IRFieldRef(final String cls, final String name, final IRType type) {
        this.cls = cls;
        this.name = name;
        this.type = type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(cls, name, type);
    }

    @Override
    public String toString() {
        return "FieldRef{" + cls + "#" + name + ',' + type + '}';
    }
}