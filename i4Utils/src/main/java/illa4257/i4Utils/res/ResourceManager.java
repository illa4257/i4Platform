package illa4257.i4Utils.res;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.concurrent.ConcurrentHashMap;

public class ResourceManager implements ResourceProvider {
    public final ConcurrentHashMap<String, ResourceProvider> fileSystems = new ConcurrentHashMap<>();

    public ResourceManager add(final String scheme, final ResourceProvider provider) {
        fileSystems.put(scheme, provider);
        return this;
    }

    @Override
    public InputStream openResource(final URI uri) throws IOException {
        final ResourceProvider fs = fileSystems.get(uri.getScheme());
        if (fs == null)
            throw new IOException("The scheme " + uri.getScheme() + " not found");
        return fs.openResource(uri);
    }
}