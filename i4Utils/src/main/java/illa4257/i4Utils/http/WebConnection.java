package illa4257.i4Utils.http;

import illa4257.i4Utils.annotations.Experimental;
import illa4257.i4Utils.annotations.Export;

import java.io.Closeable;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Experimental
public interface WebConnection extends Closeable {
    int getStatusCode();

    default String getStatus() {
        switch (getStatusCode()) {
            case 101: return "Switching Protocols";

            case 200: return "OK";

            case 301: return "Moved Permanently";
            case 302: return "Found";
            case 303: return "See Other";

            case 400: return "Bad Request";
            case 401: return "Unauthorized";
            case 402: return "Payment Required";
            case 403: return "Forbidden";
            case 404: return "Not Found";
            case 405: return "Method Not Allowed";

            case 500: return "Internal Server Error";
            case 501: return "Not Implemented";
            default: return "";
        }
    }

    @Export
    default boolean isOk() {
        final int c = getStatusCode();
        return c >= 100 && c < 300;
    }

    default List<Header> getHeaders() {
        return Collections.emptyList();
    }

    /**
     * The returned ByteBuffer instance is safe to be manipulated until you call `next()` again or until you call `close()`
     */
    CompletableFuture<ByteBuffer> next();

    InputStream getInputStream();
}