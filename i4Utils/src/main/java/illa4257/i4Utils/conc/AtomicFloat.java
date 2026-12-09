package illa4257.i4Utils.conc;

import illa4257.i4Utils.runnables.FloatUnaryOperator;

import java.io.Serializable;
import java.util.concurrent.atomic.AtomicInteger;

public class AtomicFloat extends Number implements Serializable {
    private static final long serialVersionUID = 5807953869631147647L;

    private final AtomicInteger n;

    public AtomicFloat() {
        this.n = new AtomicInteger();
    }

    public AtomicFloat(final float value) {
        this.n = new AtomicInteger(Float.floatToRawIntBits(value));
    }

    public float get() {
        return Float.intBitsToFloat(n.get());
    }

    public void set(final float v) {
        n.set(Float.floatToRawIntBits(v));
    }

    public void lazySet(final float v) {
        n.lazySet(Float.floatToRawIntBits(v));
    }

    public float getAndSet(final float v) {
        return Float.intBitsToFloat(n.getAndSet(Float.floatToRawIntBits(v)));
    }

    public boolean compareAndSet(final float expectedValue, final float newValue) {
        return n.compareAndSet(Float.floatToRawIntBits(expectedValue), Float.floatToRawIntBits(newValue));
    }

    public float getAndAdd(final float delta) {
        while (true) {
            final int o = n.get();
            final float r = Float.intBitsToFloat(o);
            if (n.compareAndSet(o, Float.floatToRawIntBits(r + delta)))
                return r;
        }
    }

    public float addAndGet(final float delta) {
        while (true) {
            final int o = n.get();
            final float v = Float.intBitsToFloat(o) + delta;
            if (n.compareAndSet(o, Float.floatToRawIntBits(v)))
                return v;
        }
    }

    public float getAndUpdate(final FloatUnaryOperator updateFunction) {
        while (true) {
            final int o = n.get();
            final float r = Float.intBitsToFloat(o);
            if (n.compareAndSet(o, Float.floatToRawIntBits(updateFunction.applyAsFloat(r))))
                return r;
        }
    }

    public float updateAndGet(final FloatUnaryOperator updateFunction) {
        while (true) {
            final int o = n.get();
            final float v = updateFunction.applyAsFloat(Float.intBitsToFloat(o));
            if (n.compareAndSet(o, Float.floatToRawIntBits(v)))
                return v;
        }
    }

    @Override
    public int intValue() {
        return Math.round(get());
    }

    @Override
    public long longValue() {
        return Math.round(get());
    }

    @Override
    public float floatValue() {
        return get();
    }

    @Override
    public double doubleValue() {
        return get();
    }

    @Override
    public String toString() {
        return Float.toString(Float.intBitsToFloat(n.get()));
    }
}