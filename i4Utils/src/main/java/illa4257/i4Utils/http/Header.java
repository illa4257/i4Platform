package illa4257.i4Utils.http;

public class Header {
    public final String name;
    public final String value;

    public Header(final String name, final String value) {
        this.name = name;
        this.value = value;
    }

    @Override
    public String toString() {
        return "Header{" + name + "=" + value + "}";
    }
}