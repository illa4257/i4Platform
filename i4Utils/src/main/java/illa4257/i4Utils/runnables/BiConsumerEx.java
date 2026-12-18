package illa4257.i4Utils.runnables;

public interface BiConsumerEx<T, U, E extends Throwable> {
    void accept(final T arg1, final U arg2) throws E;
}