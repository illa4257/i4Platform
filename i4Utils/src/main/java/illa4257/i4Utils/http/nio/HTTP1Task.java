package illa4257.i4Utils.http.nio;

import illa4257.i4Utils.Str;
import illa4257.i4Utils.logger.i4Logger;
import illa4257.i4Utils.nio.NIOWorker;
import illa4257.i4Utils.nio.tasks.BuffLand;
import illa4257.i4Utils.nio.tasks.Task;
import illa4257.i4Utils.nio.transports.SSLTransport;
import illa4257.i4Utils.http.ConInputStream;
import illa4257.i4Utils.http.Header;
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
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CoderResult;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

public class HTTP1Task extends Task {
    public static final i4Logger L = new i4Logger("HTTP/1.x").registerHandler(i4Logger.INSTANCE);

    private static final byte[]
            SPACE = " ".getBytes(StandardCharsets.UTF_8),
            HEADER_EQ = ": ".getBytes(StandardCharsets.UTF_8),
            HEADER_HOST = "Host: ".getBytes(StandardCharsets.UTF_8),
            HEADER_CONTENT_LENGTH = "Content-Length: ".getBytes(StandardCharsets.UTF_8),
            HEADER_CONNECTION_CLOSE = "Connection: close\r\n".getBytes(StandardCharsets.UTF_8),
            HEADER_CONNECTION_KEEP_ALIVE = "Connection: keep-alive\r\n".getBytes(StandardCharsets.UTF_8),
            HTTP1_1 = " HTTP/1.1\r\n".getBytes(StandardCharsets.UTF_8),
            HTTP1_0 = " HTTP/1.0\r\n".getBytes(StandardCharsets.UTF_8),
            LN = "\r\n".getBytes(StandardCharsets.UTF_8);

    private final SocketChannel channel;
    private final URI uri;
    private ByteBuffer b = null;
    private final CharsetEncoder enc = StandardCharsets.US_ASCII.newEncoder();
    private final CompletableFuture<WebConnection> future;

    private H1Con con = null;
    private CompletableFuture<ByteBuffer> f = null;

    private static abstract class H1Con implements WebConnection {
        private int statusCode;
        private String status;
        private List<Header> headers = new ArrayList<>();

        @Override
        public int getStatusCode() {
            return statusCode;
        }

        @Override
        public String getStatus() {
            return status;
        }

        @Override
        public List<Header> getHeaders() {
            return headers;
        }
    }

    private boolean closed = false;

    private final SSLEngine sslEngine;
    private final WebRequest request;

    public HTTP1Task(
            final WebRequest request,
            final CompletableFuture<WebConnection> future,
            final SocketChannel channel,
            final URI uri,
            final boolean secure
    ) {
        this.future = future;
        this.channel = channel;
        this.uri = uri;
        this.request = Objects.requireNonNull(request);
        if (secure)
            sslEngine = request.sslEngineFactory.apply(request, uri);
        else
            sslEngine = null;
    }

    @Override
    public Task setBase(final NIOWorker worker, final SelectionKey key) {
        super.setBase(worker, key);
        if (sslEngine != null) {
            try {
                sslEngine.setUseClientMode(true);
                //NIOOptional.setApplicationProtocols(sslEngine.getSSLParameters(), new String[] { "http/1.0" });
                sslEngine.beginHandshake();
            } catch (final SSLException e) {
                worker.land.recycle(b);
                i4Logger.INSTANCE.w(e);
                throw new RuntimeException(e);
            }
        }
        worker.balancer.scheduler().schedule(() -> {
            try {
                if (channel.finishConnect())
                    return;
                channel.close();
                final Selector selector = transport.getSelectionKey().selector();
                future.completeExceptionally(new TimeoutException());
                keepAlive = false;
                onEnd();
                selector.wakeup();
            } catch (Exception ignored) {}
        }, request.connectTimeout, request.connectTimeoutUnit);
        return this;
    }

    private Iterator<Header> headers;

    private void enc(final String s) {
        final CoderResult r = enc.encode(CharBuffer.wrap(s), b, true);
        if (r == CoderResult.OVERFLOW)
            throw new RuntimeException("Overflow");
    }

    private byte state = -2;
    private final StringBuilder str = new StringBuilder();
    private boolean trailing = false;
    private String headerName;

    private byte mode = 0;
    private int len, oldLimit = -1;
    private boolean keepAlive = false;

    @Override
    public void tick() throws Exception {
        if (closed)
            throw new RuntimeException("Closed");
        if (state == -2) {
            state = 0;
            if (!channel.finishConnect())
                return;
            if (sslEngine != null) {
                final ByteBuffer buff = worker.land.bl1();
                buff.flip();
                transport = new SSLTransport(transport, sslEngine, buff);
            }
            transport.interestOps(SelectionKey.OP_WRITE);
            b = worker.land.bl1();
            enc(request.method.toUpperCase());
            b.put(SPACE);
            enc(Str.or(uri.getPath(), "/"));
            if (Str.isNotEmpty(uri.getQuery())) {
                b.put((byte) '?');
                enc(uri.getQuery());
            }
            b.put(request.http1_1 ? HTTP1_1 : HTTP1_0);
            b.put(HEADER_HOST);
            enc(uri.getHost());
            if (uri.getPort() != -1 && uri.getPort() != (sslEngine != null ? 443 : 80)) {
                b.put((byte) ':');
                enc(Integer.toString(uri.getPort()));
            }
            b.put(LN);
            if (request.keepAlive)
                b.put(HEADER_CONNECTION_KEEP_ALIVE);
            else
                b.put(HEADER_CONNECTION_CLOSE);
            b.flip();
            headers = request.headers.iterator();
            if (write(b, false))
                return;
        }
        if (headers != null) {
            while (headers.hasNext()) {
                b.clear();
                final Header h = headers.next();
                enc(h.name);
                b.put(HEADER_EQ);
                enc(h.value);
                b.put(LN);
                b.flip();
                if (write(b, false))
                    return;
            }
            transport.interestOps(SelectionKey.OP_READ);
            headers = null;
            b.clear();
            b.put(LN);
            b.flip();
            if (request.readBufferSize > BuffLand.S0 && request.readBufferSize <= BuffLand.S1) {
                if (write(b, false))
                    return;
                b.clear();
            } else {
                if (transport instanceof SSLTransport)
                    ((SSLTransport) transport).updateFeeder(request.readBufferSize);
                if (write(b, true)) {
                    b = worker.land.auto(request.readBufferSize);
                    return;
                }
                b = worker.land.auto(request.readBufferSize);
            }
        } else
            b.clear();
        final int r = read(b);
        if (r == -1) {
            keepAlive = false;
            onEnd();
            if (con == null || state != -1)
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

        m:
        while (state != -1)
            switch (state) {
                case 0:
                    if (con == null)
                        con = new H1Con() {
                            private InputStream is = null;

                            private boolean first = true;

                            @Override
                            public CompletableFuture<ByteBuffer> next() {
                                if (first) {
                                    first = false;
                                    final CompletableFuture<ByteBuffer> f1 = f;
                                    f = null;
                                    return f1;
                                }
                                if (f == null) {
                                    if (closed)
                                        return null;
                                    if (handleMode()) {
                                        f = new CompletableFuture<>();
                                        transport.interestOps(SelectionKey.OP_READ);
                                        //noinspection resource
                                        transport.getSelectionKey().selector().wakeup();
                                    } else
                                        return CompletableFuture.completedFuture(b);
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
                            public void close() {
                                onEnd();
                            }
                        };
                    while (b.hasRemaining()) {
                        final char ch = (char) (b.get() & 0xFF);
                        if (ch == '\r' || ch == '\n')
                            throw new RuntimeException("Invalid response");
                        if (ch == ' ') {
                            final String p = str.toString().toUpperCase();
                            if (p.startsWith("HTTP/")) {
                                if (p.equals("HTTP/1.1"))
                                    keepAlive = true;
                                state = 1;
                            } else {
                                state = 6;
                                b.position(0);
                            }
                            str.setLength(0);
                            continue m;
                        }
                        str.append(ch);
                        if (str.length() > 16)
                            throw new RuntimeException("Too long protocol name");
                    }
                    return;
                case 1:
                    while (b.hasRemaining()) {
                        final char ch = (char) (b.get() & 0xFF);
                        if (ch == ' ') {
                            con.statusCode = Integer.parseInt(str.toString());
                            str.setLength(0);
                            state = 2;
                            continue m;
                        }
                        if (ch < '0' || ch > '9')
                            throw new RuntimeException("Invalid status code, char=" + ch);
                        str.append(ch);
                    }
                    return;
                case 2:
                    while (b.hasRemaining()) {
                        final char ch = (char) (b.get() & 0xFF);
                        if (ch == '\r')
                            trailing = true;
                        if (ch == '\r' || ch == '\n') {
                            con.status = str.toString();
                            str.setLength(0);
                            state = 3;
                            continue m;
                        }
                        str.append(ch);
                    }
                    return;
                case 3: // header name
                    while (b.hasRemaining()) {
                        final char ch = (char) (b.get() & 0xFF);
                        if (trailing && ch == '\n') {
                            trailing = false;
                            continue;
                        }
                        if (trailing)
                            trailing = false;
                        if (str.length() == 0) {
                            if (ch == '\r') {
                                trailing = true;
                                state = 5;
                                continue m;
                            }
                            if (ch == '\n') {
                                state = 6;
                                continue m;
                            }
                        }
                        if (ch == '\r' || ch == '\n')
                            throw new RuntimeException("Invalid header");
                        if (ch == ':') {
                            headerName = str.toString();
                            str.setLength(0);
                            state = 4;
                            continue m;
                        }
                        str.append(ch);
                    }
                    return;
                case 4:
                    while (b.hasRemaining()) {
                        final char ch = (char) (b.get() & 0xFF);
                        if (ch == '\r')
                            trailing = true;
                        if (ch == '\r' || ch == '\n') {
                            con.headers.add(new Header(headerName, str.toString()));
                            switch (headerName.toLowerCase()) {
                                case "content-length":
                                    len = Integer.parseInt(str.toString());
                                    mode = 1;
                                    break;
                                case "transfer-encoding":
                                    if (!str.toString().equalsIgnoreCase("chunked"))
                                        break;
                                    len = -1;
                                    mode = 2;
                                    break;
                                case "connection":
                                    switch (str.toString().toLowerCase()) {
                                        case "keep-alive":
                                            keepAlive = true;
                                            break;
                                        case "closed":
                                            keepAlive = false;
                                            break;
                                    }
                                    break;
                            }
                            state = 3;
                            str.setLength(0);
                            headerName = null;
                            continue m;
                        }
                        if ((ch == ' ' || ch == '\t') && str.length() == 0)
                            continue;
                        str.append(ch);
                    }
                    return;
                case 5:
                    if (!b.hasRemaining())
                        return;
                    if ((b.get(b.position()) & 0xFF) == '\n') {
                        trailing = false;
                        b.get();
                    }
                    state = 6;
                case 6:
                    con.headers = Collections.unmodifiableList(con.headers);
                    state = 7;
                case 7:
                    if (mode == 0)
                        keepAlive = false;
                    if (handleMode())
                        return;
                    transport.interestOps(0);
                    f = CompletableFuture.completedFuture(b);
                    future.complete(con);
                    state = -1;
                    return;
            }
        if (handleMode())
            return;
        transport.interestOps(0);
        final CompletableFuture<ByteBuffer> f1 = f;
        f = null;
        f1.complete(b);
    }

    public boolean handleMode() {
        m:
        while (true)
            switch (mode) {
                case 0:
                    return false;
                case 1:
                    if (b.remaining() >= len) {
                        oldLimit = b.limit();
                        b.limit(b.position() + len);
                        len = 0;
                    } else
                        len -= b.remaining();
                    return false;
                case 2:
                    while (b.hasRemaining()) {
                        final char ch = (char) (b.get() & 0xFF);
                        if (ch == '\r') {
                            mode = 3;
                            continue m;
                        }
                        if (ch == '\n') {
                            mode = 4;
                            continue m;
                        }
                        if (
                                (ch >= '0' && ch <= '9') ||
                                        (ch >= 'a' && ch <= 'f') ||
                                        (ch >= 'A' && ch <= 'F')
                        ) {
                            str.append(ch);
                            continue;
                        }
                        throw new RuntimeException("Unknown length character " + ch);
                    }
                    return true;
                case 3: {
                    if (!b.hasRemaining())
                        return true;
                    final char ch = (char) (b.get() & 0xFF);
                    if (ch != '\n')
                        b.position(b.position() - 1);
                    mode = 4;
                }
                case 4:
                    len = Integer.parseInt(str.toString(), 16);
                    str.setLength(0);
                    if (len == 0) {
                        len = -1;
                        mode = 7;
                        break;
                    }
                    if (b.remaining() > len) {
                        oldLimit = b.limit();
                        b.limit(b.position() + len);
                        len = 0;
                        mode = 6;
                    } else
                        len -= b.remaining();
                    return false;
                case 6:
                    b.limit(oldLimit);
                    oldLimit = -1;
                    mode = 7;
                case 7: {
                    if (!b.hasRemaining())
                        return true;
                    final char ch = (char) (b.get() & 0xFF);
                    if (ch == '\n') {
                        mode = 9;
                        break;
                    }
                    if (ch == '\r')
                        mode = 8;
                    else
                        throw new RuntimeException("Malformed payload end " + ch);
                }
                case 8: {
                    if (!b.hasRemaining())
                        return true;
                    final char ch = (char) (b.get() & 0xFF);
                    if (ch != '\n')
                        b.position(b.position() - 1);
                    mode = 9;
                }
                case 9:
                    if (len == -1) {
                        onEnd();
                        return false;
                    }
                    mode = 2;
                    break;
                default:
                    throw new RuntimeException("Unknown mode " + mode);
            }
    }

    public void onEnd() {
        if (closed)
            return;
        closed = true;
        if (request.keepAlive && keepAlive) {
            L.d("Save to a pool.");
        }
        try {
            transport.close();
        } catch (final IOException e) {
            L.e(e);
        }
        if (b != null) {
            final int r = b.capacity(), l = b.limit();
            b.limit(r);
            for (int i = 0; i < r; i++)
                b.put(i, (byte) 0x00);
            b.limit(l);
            worker.land.recycle(b);
            b = null;
        }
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
