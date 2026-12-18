package illa4257.i4Utils.runnables;

public interface ConsumerEx<T, E extends Throwable> {
    void accept(final T arg) throws E;
}