package illa4257.i4Utils.nio;

import illa4257.i4Utils.logger.i4Logger;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

public class RBBalancer implements NIOBalancer {
    public static final i4Logger L = new i4Logger("RBBalancer").registerHandler(i4Logger.INSTANCE);

    private volatile NIOWorker[] threads = null;

    private static final AtomicInteger roundRobin = new AtomicInteger();

    public final boolean daemon;

    public final ScheduledExecutorService scheduler;

    public RBBalancer(final boolean daemon) {
        this.daemon = daemon;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            final Thread t = new Thread(r);
            t.setDaemon(daemon);
            t.setPriority(Thread.MAX_PRIORITY);
            return t;
        });
    }

    @Override
    public boolean daemon() {
        return daemon;
    }

    @Override
    public ScheduledExecutorService scheduler() {
        return scheduler;
    }

    @Override
    public void accept(final NIOWorker.Bind bind) {
        while (true) {
            final NIOWorker[] l = threads;
            if (l.length == 0) {
                try {
                    bind.channel.close();
                } catch (final Exception ex) {
                    L.e(ex);
                }
                bind.task.recycle();
                return;
            }
            final NIOWorker w = l[roundRobin.getAndIncrement() % l.length];
            if (!w.isAlive)
                continue;
            w.channels.offer(bind);
            w.selector.wakeup();
            return;
        }
    }

    public synchronized RBBalancer set(final int n) throws IOException {
        if (n < 0)
            throw new IllegalArgumentException();
        if (threads == null) {
            final NIOWorker[] nt = new NIOWorker[n];
            for (int i = 0; i < n; i++)
                nt[i] = new NIOWorker(this);
            threads = nt;
            return this;
        }
        if (n == threads.length)
            return this;
        final NIOWorker[] nt = new NIOWorker[n], ot = threads;
        if (n > ot.length) {
            System.arraycopy(ot, 0, nt, 0, ot.length);
            for (int i = 0; i < n; i++)
                nt[i] = new NIOWorker(this);
            threads = nt;
            return this;
        }
        System.arraycopy(ot, 0, nt, 0, n);
        threads = nt;
        for (int i = n; i < ot.length; i++) {
            ot[i].isAlive = false;
            ot[i].selector.wakeup();
        }
        return this;
    }
}