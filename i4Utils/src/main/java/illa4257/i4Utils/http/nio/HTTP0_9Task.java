package illa4257.i4Utils.http.nio;

import illa4257.i4Utils.Str;
import illa4257.i4Utils.logger.i4Logger;
import illa4257.i4Utils.nio.NIOWorker;
import illa4257.i4Utils.nio.tasks.Task;
import illa4257.i4Utils.nio.transports.SSLTransport;
import illa4257.i4Utils.http.ConInputStream;
import illa4257.i4Utils.http.WebConnection;
import illa4257.i4Utils.http.WebRequest;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

public class HTTP0_9Task extends Task {
    private static final CharBuffer
            GET = CharBuffer.wrap("GET "),
            LN = CharBuffer.wrap("\r\n");

    private final SocketChannel channel;
    private final URI uri;
    private ByteBuffer b = null;
    private final CharsetEncoder enc = StandardCharsets.US_ASCII.newEncoder();
    private final CompletableFuture<WebConnection> future;

    private WebConnection con = null;
    private CompletableFuture<ByteBuffer> f = null;

    private boolean closed = false;

    private final SSLEngine sslEngine;

    public HTTP0_9Task(final WebRequest request, final CompletableFuture<WebConnection> future, final SocketChannel channel, final URI uri) {
        this.future = future;
        this.channel = channel;
        this.uri = uri;
        if (request != null)
            sslEngine = request.sslEngineFactory.apply(request, uri);
        else
            sslEngine = null;
    }

    @Override
    public Task setBase(final NIOWorker worker, final SelectionKey key) {
        super.setBase(worker, key);
        if (sslEngine != null) {
            final ByteBuffer buff = worker.land.bl1();
            buff.flip();
            try {
                sslEngine.setUseClientMode(true);
                sslEngine.beginHandshake();
                transport = new SSLTransport(transport, sslEngine, buff);
            } catch (final SSLException e) {
                worker.land.recycle(b);
                i4Logger.INSTANCE.w(e);
                throw new RuntimeException(e);
            }
        }
        return this;
    }

    @Override
    public void tick() throws Exception {
        if (closed)
            throw new RuntimeException("Closed");
        if (b == null) {
            channel.finishConnect();
            transport.interestOps(SelectionKey.OP_READ);
            b = worker.land.bl1();
            enc.encode(GET.duplicate(), b, false);
            enc.encode(CharBuffer.wrap(Str.or(uri.getPath(), "/")), b, false);
            enc.encode(LN.duplicate(), b, true);
            b.flip();
            if (write(b, false))
                return;
        }
        b.clear();
        final int r = read(b);
        if (r == -1) {
            transport.close();
            worker.land.recycle(b);
            b = null;
            closed = true;
            if (con == null)
                future.completeExceptionally(new RuntimeException());
            else {
                final CompletableFuture<ByteBuffer> f1 = f;
                f = null;
                f1.complete(null);
            }
            return;
        }
        b.flip();
        if (!b.hasRemaining())
            return;
        transport.interestOps(0);
        if (con != null) {
            final CompletableFuture<ByteBuffer> f1 = f;
            f = null;
            f1.complete(b);
            return;
        }
        f = CompletableFuture.completedFuture(b);
        con = new WebConnection() {
            @Override
            public int getStatusCode() {
                return 200;
            }

            private InputStream is = null;

            private boolean first = true;

            @Override
            public CompletableFuture<ByteBuffer> next() {
                if (closed)
                    return null;
                if (first) {
                    first = false;
                    final CompletableFuture<ByteBuffer> f1 = f;
                    f = null;
                    return f1;
                }
                if (f == null) {
                    f = new CompletableFuture<>();
                    transport.interestOps(SelectionKey.OP_READ);
                    //noinspection resource
                    transport.getSelectionKey().selector().wakeup();
                }
                return f;
            }

            @Override
            public InputStream getInputStream() {
                if (is == null)
                    is = new ConInputStream(this);
                return is;
            }

            @Override
            public void close() throws IOException {
                if (closed)
                    return;
                closed = true;
                transport.close();
                worker.land.recycle(b);
                b = null;
            }
        };
        future.complete(con);
    }

    @Override
    public void recycle() {
        super.recycle();
        closed = true;
        if (b != null) {
            worker.land.recycle(b);
            b = null;
        }
    }
}
