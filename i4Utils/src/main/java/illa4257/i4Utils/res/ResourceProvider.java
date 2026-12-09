package illa4257.i4Utils.res;

import illa4257.i4Utils.annotations.Export;
import illa4257.i4Utils.annotations.NotNull;
import illa4257.i4Utils.web.i4URI;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;

public interface ResourceProvider {
    @Deprecated
    default InputStream openResource(final i4URI uri) throws IOException {
        try {
            return openResource(new URI(uri.toString()));
        } catch (final URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }

    @NotNull
    InputStream openResource(final URI uri) throws IOException;

    @Export
    @NotNull
    default InputStream openResource(final String path) throws IOException {
        try {
            return openResource(new URI(path));
        } catch (final URISyntaxException ex) {
            throw new RuntimeException(ex);
        }
    }
}