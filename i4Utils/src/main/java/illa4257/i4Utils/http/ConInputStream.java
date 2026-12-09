package illa4257.i4Utils.http;

import illa4257.i4Utils.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;

public class ConInputStream extends InputStream {
    private final WebConnection connection;
    private CompletableFuture<ByteBuffer> future;
    private ByteBuffer buffer = null;

    public ConInputStream(final WebConnection connection) {
        this.connection = connection;
        future = connection.next();
    }

    /*@Override
    public int available() throws IOException {
        final ByteBuffer b = buffer;
        return b != null ? b.remaining() : 0;
    }*/

    @Override
    public int read() throws IOException {
        if (future == null)
            return -1;
        if (buffer == null) {
            final ByteBuffer b = future.join();
            if (b == null || !b.hasRemaining()) {
                future = null;
                return -1;
            }
            final int r = b.get() & 0xFF;
            if (b.hasRemaining())
                buffer = b;
            else
                future = connection.next();
            return r;
        }
        final ByteBuffer b = buffer;
        final int r = b.get() & 0xFF;
        if (!b.hasRemaining()) {
            buffer = null;
            future = connection.next();
        }
        return r;
    }

    @Override
    public int read(@NotNull final byte[] array, final int off, final int len) throws IOException {
        if (future == null)
            return -1;
        if (buffer == null) {
            final ByteBuffer b = future.join();
            if (b == null || !b.hasRemaining()) {
                future = null;
                return -1;
            }
            if (len > b.remaining()) {
                final int r = b.remaining();
                b.get(array, off, r);
                future = connection.next();
                return r;
            }
            b.get(array, off, len);
            if (b.hasRemaining())
                buffer = b;
            else
                future = connection.next();
            return len;
        }
        final ByteBuffer b = buffer;
        if (len > b.remaining()) {
            final int r = b.remaining();
            b.get(array, off, r);
            buffer = null;
            future = connection.next();
            return r;
        }
        b.get(array, off, len);
        if (!b.hasRemaining()) {
            buffer = null;
            future = connection.next();
        }
        return len;
    }

    @Override
    public void close() throws IOException {
        future = null;
        buffer = null;
        connection.close();
    }
}