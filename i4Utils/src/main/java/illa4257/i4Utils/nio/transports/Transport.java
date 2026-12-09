package illa4257.i4Utils.nio.transports;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

public interface Transport {
    SelectionKey getSelectionKey();

    int interestOps();
    void interestOps(final int interest);

    void attach(final Object obj);
    Object attachment();

    default void write(final ByteBuffer buffer) throws IOException {
        throw new IOException("Unsupported operation");
    }

    default int read(final ByteBuffer buffer) throws IOException {
        throw new IOException("Unsupported operation");
    }

    default SocketChannel accept() throws IOException {
        throw new IOException("Unsupported operation");
    }

    void close() throws IOException;
}