package illa4257.i4Utils.nio;

import illa4257.i4Utils.nio.tasks.Task;

import java.nio.channels.SelectableChannel;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ScheduledExecutorService;

public interface NIOBalancer {
    boolean daemon();

    default void accept(final SelectableChannel channel, final Task task, final int ops) {
        accept(new NIOWorker.Bind(channel, task, ops));
    }

    void accept(final NIOWorker.Bind bind);
    default void runTask(final Runnable runnable) {
        //noinspection resource
        ForkJoinPool.commonPool().submit(runnable);
    }

    ScheduledExecutorService scheduler();
}