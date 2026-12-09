package illa4257.i4Utils.http;

import illa4257.i4Utils.annotations.NotNull;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

public interface WebFactory {
    @NotNull
    CompletableFuture<WebConnection> getAsync(final WebRequest request, final URI uri);
}