package illa4257.i4Utils.nio.tasks;

import illa4257.i4Utils.logger.i4Logger;
import illa4257.i4Utils.nio.NIOWorker;
import illa4257.i4Utils.nio.transports.ServerTransport;
import illa4257.i4Utils.nio.transports.Transport;
import illa4257.i4Utils.runnables.FunctionEx;

import java.io.IOException;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

public class AcceptTask extends Task {
    public static final i4Logger L = new i4Logger("AcceptTask").registerHandler(i4Logger.INSTANCE);

    public final FunctionEx<SocketChannel, NIOWorker.Bind, IOException> accept;

    public AcceptTask(final FunctionEx<SocketChannel, NIOWorker.Bind, IOException> accept) {
        this.accept = accept;
    }

    @Override
    protected Transport newTransport(final SelectionKey key) {
        return new ServerTransport(key);
    }

    @Override
    public void tick() throws Exception {
        final SocketChannel c = transport.accept();
        if (c == null) {
            L.w("Ghost trigger.");
            return;
        }
        final NIOWorker.Bind b;
        try {
            b = accept.apply(c);
        } catch (final IOException ex) {
            L.e(ex);
            try {
                c.close();
            } catch (final Exception ignored) {}
            return;
        }
        balancer.accept(b);
    }
}