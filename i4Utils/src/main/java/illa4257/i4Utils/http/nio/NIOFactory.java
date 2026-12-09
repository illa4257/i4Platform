package illa4257.i4Utils.http.nio;

import illa4257.i4Utils.annotations.NotNull;
import illa4257.i4Utils.logger.i4Logger;
import illa4257.i4Utils.nio.RBBalancer;
import illa4257.i4Utils.http.WebConnection;
import illa4257.i4Utils.http.WebFactory;
import illa4257.i4Utils.http.WebRequest;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.CharBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.util.concurrent.CompletableFuture;

public class NIOFactory implements WebFactory {
    public static final i4Logger L = new i4Logger("NIO Web Factory").registerHandler(i4Logger.INSTANCE);
    public static final RBBalancer balancer = new RBBalancer(true);
    private static final ThreadLocal<CharBuffer> charBuff = ThreadLocal.withInitial(() -> CharBuffer.allocate(1024));

    public static final boolean failed;

    static {
        boolean fail = true;
        try {
            balancer.set(1);
            fail = false;
        } catch (final IOException ex) {
            L.e(ex);
        }
        failed = fail;
    }

    @NotNull
    @Override
    public CompletableFuture<WebConnection> getAsync(final WebRequest request, final URI uri) {
        final CompletableFuture<WebConnection> future = new CompletableFuture<>();
        if (failed) {
            future.completeExceptionally(new RuntimeException());
            return future;
        }
        http1(future, request, uri, "https".equalsIgnoreCase(uri.getScheme()));
        return future;
    }

    private void http1(final CompletableFuture<WebConnection> future, final WebRequest request, final URI uri, final boolean secure) {
        if (request.http1_0 || request.http1_1)
            try {
                final SocketChannel channel = SocketChannel.open();
                channel.configureBlocking(false);
                channel.connect(new InetSocketAddress(uri.getHost(),
                        uri.getPort() != -1 ? uri.getPort() :
                                secure ? 443 : 80));
                balancer.accept(channel, new HTTP1Task(request, future, channel, uri, secure), SelectionKey.OP_CONNECT);
            } catch (final IOException e) {
                future.completeExceptionally(e);
            }
        else
            http0_9(future, request, uri, secure);
    }

    private void http0_9(final CompletableFuture<WebConnection> future, final WebRequest request, final URI uri, final boolean secure) {
        if (request.http0_9 && "get".equalsIgnoreCase(request.method))
            try {
                final SocketChannel channel = SocketChannel.open();
                channel.configureBlocking(false);
                channel.connect(new InetSocketAddress(uri.getHost(),
                        uri.getPort() != -1 ? uri.getPort() :
                                secure ? 443 : 80));
                balancer.accept(channel, new HTTP0_9Task(secure ? request : null, future, channel, uri), SelectionKey.OP_CONNECT);
            } catch (final IOException e) {
                future.completeExceptionally(e);
            }
        else
            future.completeExceptionally(new RuntimeException());
    }
}
