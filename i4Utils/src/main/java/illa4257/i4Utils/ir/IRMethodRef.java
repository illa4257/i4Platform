package illa4257.i4Utils.ir;

import java.util.ArrayList;

public class IRMethodRef {
    public String cls = null, name = null;
    public IRType type;
    public ArrayList<IRType> params = new ArrayList<>();

    public IRMethodRef() {}
    public IRMethodRef(final String cls, final String name, final IRType type) {
        this.cls = cls;
        this.name = name;
        this.type = type;
    }

    public IRMethodRef addParam(final IRType param) {
        params.add(param);
        return this;
    }

    @Override
    public String toString() {
        return "MethodRef{" + cls + '#' + name + params + ',' + type + '}';
    }
}