package illa4257.i4Utils.nio;

import illa4257.i4Utils.logger.i4Logger;
import illa4257.i4Utils.nio.tasks.BuffLand;
import illa4257.i4Utils.nio.tasks.Task;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectableChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.concurrent.ConcurrentLinkedQueue;

public class NIOWorker extends Thread {
    public static final i4Logger L = new i4Logger("NIOWorker").registerHandler(i4Logger.INSTANCE);

    public final Selector selector;
    public volatile boolean isAlive = true;
    public final ConcurrentLinkedQueue<Bind> channels = new ConcurrentLinkedQueue<>();

    public static class Bind {
        public final SelectableChannel channel;
        public final Task task;
        public final int ops;

        public Bind(final SelectableChannel channel, final Task task, final int ops) {
            this.channel = channel;
            this.task = task;
            this.ops = ops;
        }
    }

    public final BuffLand land = new BuffLand();

    public ByteBuffer bl1 = land.bl1();

    public final NIOBalancer balancer;

    public NIOWorker(final NIOBalancer balancer) throws IOException {
        this.balancer = balancer;
        this.selector = Selector.open();
        setName("NIO Worker #" + super.hashCode());
        setPriority(Thread.MAX_PRIORITY);
        setDaemon(balancer.daemon());
        start();
    }

    @Override
    public void run() {
        try {
            while (isAlive) {
                selector.select();
                for (final SelectionKey key : selector.selectedKeys())
                    try {
                        ((Task) key.attachment()).tick();
                    } catch (final Throwable ex) {
                        L.e(ex);
                        try {
                            ((Task) key.attachment()).recycle();
                        } catch (final Throwable ex1) {
                            L.e(ex1);
                            try {
                                key.channel().close();
                            } catch (final IOException ignored) {}
                        }
                        key.cancel();
                        bl1.clear();
                    }
                selector.selectedKeys().clear();
                Bind bind;
                while ((bind = channels.poll()) != null)
                    //noinspection MagicConstant
                    bind.task.setBase(this, bind.channel.register(selector, bind.ops, bind.task));
            }
            for (final SelectionKey key : selector.keys()) {
                key.cancel();
                balancer.accept(key.channel(), (Task) key.attachment(), key.interestOps());
            }
            Bind sch;
            while ((sch = channels.poll()) != null)
                balancer.accept(sch);
            selector.close();
        } catch (final Throwable ex) {
            L.e(ex);
        }
    }
}
