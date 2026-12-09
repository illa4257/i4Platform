package illa4257.i4Utils.res;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

public class ClassLoaderResourceProvider implements ResourceProvider {
    public final ClassLoader classLoader;

    public ClassLoaderResourceProvider(final ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    @Override
    public InputStream openResource(final URI uri) throws IOException {
        if (uri.getPath() == null)
            throw new IOException("No path");
        final InputStream is = ClassLoader.getSystemResourceAsStream(uri.getPath().startsWith("/") ?
                uri.getPath().substring(1) : uri.getPath());
        if (is == null)
            throw new IOException("No resource " +
                    (uri.getPath().startsWith("/") ? uri.getPath().substring(1) : uri.getPath()));
        return is;
    }
}
