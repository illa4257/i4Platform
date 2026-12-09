package illa4257.i4Utils.nio.transports;

import java.io.IOException;
import java.nio.channels.SelectionKey;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;

public class ServerTransport implements Transport {
    public final SelectionKey key;
    public final ServerSocketChannel channel;

    public ServerTransport(final SelectionKey key) {
        this.key = key;
        this.channel = (ServerSocketChannel) key.channel();
    }

    @Override
    public SelectionKey getSelectionKey() {
        return key;
    }

    @Override
    public int interestOps() {
        return key.interestOps();
    }

    @Override
    public void interestOps(final int interest) {
        //noinspection MagicConstant
        key.interestOps(interest);
    }

    @Override
    public void attach(final Object obj) {
        key.attach(obj);
    }

    @Override
    public Object attachment() {
        return key.attachment();
    }

    @Override
    public SocketChannel accept() throws IOException {
        return channel.accept();
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }
}
