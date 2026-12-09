package illa4257.i4Utils.nio.transports;

import illa4257.i4Utils.nio.NIOBalancer;
import illa4257.i4Utils.nio.NIOWorker;
import illa4257.i4Utils.nio.tasks.BuffLand;
import illa4257.i4Utils.nio.tasks.Task;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;

public class SSLTransport extends RawTransport {
    private static final ByteBuffer ZERO = ByteBuffer.allocateDirect(0);

    public final SSLEngine engine;
    private int interestOps = 0;
    private ByteBuffer netIn;
    private final ByteBuffer netOut;
    private byte status = 0;
    private boolean allow = false;

    public SSLTransport(final SelectionKey key, final SSLEngine engine, final ByteBuffer feeder) {
        super(key);
        this.engine = engine;
        this.netIn = feeder;
        netOut = getWorker().land.bl1();
    }

    public SSLTransport(final Transport transport, final SSLEngine engine, final ByteBuffer feeder) {
        super(transport.getSelectionKey());
        this.engine = engine;
        this.netIn = feeder;
        interestOps = transport.interestOps();
        netOut = getWorker().land.bl1();
    }

    public NIOWorker getWorker() {
        return ((Task) key.attachment()).worker;
    }

    public void updateFeeder(final int bufferSize) {
        final ByteBuffer n = getWorker().land.auto(bufferSize);
        n.put(netIn);
        getWorker().land.recycle(netIn);
        n.flip();
        netIn = n;
    }

    @Override public int interestOps() { return interestOps; }
    @Override public void interestOps(final int interest) {
        interestOps = interest;
        if (allow)
            //noinspection MagicConstant
            key.interestOps(interest);
    }

    public boolean check() throws IOException {
        if (status == 3)
            return false;
        SSLEngineResult.HandshakeStatus s = engine.getHandshakeStatus();
        SSLEngineResult r;
        while (true) {
            if (status == 1) {
                channel.write(netOut);
                if (netOut.hasRemaining())
                    return true;
                status = 0;
                netOut.clear();
            }
            if (status == 2) {
                final int l = channel.read(netIn);
                if (l == -1)
                    throw new IOException("End of stream");
                if (l == 0)
                    return true;
                status = 0;
                netIn.flip();
            }
            if (s == SSLEngineResult.HandshakeStatus.FINISHED || s == SSLEngineResult.HandshakeStatus.NOT_HANDSHAKING)
                break;
            if (allow)
                allow = false;
            switch (s) {
                case NEED_UNWRAP:
                    r = engine.unwrap(netIn, ZERO);
                    switch (r.getStatus()) {
                        case OK:
                            break;
                        case BUFFER_UNDERFLOW:
                            netIn.compact();
                            status = 2;
                            key.interestOps(SelectionKey.OP_READ);
                            return true;
                        default:
                            throw new RuntimeException("Unknown status " + r.getStatus());
                    }
                    s = r.getHandshakeStatus();
                    break;
                case NEED_TASK:
                    final NIOWorker worker = ((Task) key.attachment()).worker;
                    final NIOBalancer balancer = worker.balancer;
                    key.interestOps(0);
                    balancer.runTask(() -> {
                        engine.getDelegatedTask().run();
                        key.interestOps(SelectionKey.OP_WRITE);
                        worker.selector.wakeup();
                    });
                    return true;
                case NEED_WRAP:
                    r = engine.wrap(ZERO, netOut);
                    switch (r.getStatus()) {
                        case OK:
                            break;
                        case CLOSED:
                            status = 3;
                            return false;
                        default:
                            throw new RuntimeException("Unknown status " + r.getStatus());
                    }
                    netOut.flip();
                    channel.write(netOut);
                    if (netOut.hasRemaining()) {
                        status = 1;
                        key.interestOps(SelectionKey.OP_WRITE);
                        return true;
                    } else
                        netOut.clear();
                    s = r.getHandshakeStatus();
                    break;
                default:
                    throw new RuntimeException("Unknown handshake status " + s);
            }
        }
        //noinspection MagicConstant
        key.interestOps(interestOps);
        allow = true;
        return false;
    }

    @Override
    public void write(final ByteBuffer buffer) throws IOException {
        if (check())
            return;
        engine.wrap(buffer, netOut);
        netOut.flip();
        channel.write(netOut);
        if (netOut.hasRemaining())
            status = 1;
        else
            netOut.clear();
    }

    @Override
    public int read(final ByteBuffer buffer) throws IOException {
        if (check())
            return 0;
        netIn.compact();
        int l = channel.read(netIn);
        if (l == -1)
            return -1;
        netIn.flip();
        int n = 0;
        while (netIn.hasRemaining()) {
            if (check())
                break;
            final SSLEngineResult res = engine.unwrap(netIn, buffer);
            n += res.bytesProduced();
            if (res.getStatus() == SSLEngineResult.Status.BUFFER_UNDERFLOW || res.getStatus() == SSLEngineResult.Status.BUFFER_OVERFLOW)
                break;
        }
        return n;
    }

    @Override
    public void close() throws IOException {
        engine.closeOutbound();
        engine.wrap(ZERO, netOut);
        netOut.flip();
        channel.write(netOut);
        final BuffLand l = getWorker().land;
        l.bl1(netIn);
        if (netOut.hasRemaining()) {
            key.attach(new Task() {
                @Override
                public void tick() throws Exception {
                    key.interestOps(SelectionKey.OP_WRITE);
                    channel.write(netOut);
                    if (netOut.hasRemaining())
                        return;
                    l.bl1(netOut);
                    SSLTransport.super.close();
                }

                @Override
                public void recycle() {
                    super.recycle();
                    try {
                        SSLTransport.super.close();
                    } catch (final Exception ignored) {}
                }
            });
            return;
        }
        l.bl1(netOut);
        super.close();
    }
}