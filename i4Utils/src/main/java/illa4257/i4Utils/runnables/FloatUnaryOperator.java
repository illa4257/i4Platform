package illa4257.i4Utils.runnables;

import java.util.Objects;

@FunctionalInterface
public interface FloatUnaryOperator {
    float applyAsFloat(final float operand);

    default FloatUnaryOperator compose(FloatUnaryOperator before) {
        Objects.requireNonNull(before);
        return t -> applyAsFloat(before.applyAsFloat(t));
    }

    default FloatUnaryOperator andThen(FloatUnaryOperator after) {
        Objects.requireNonNull(after);
        return t -> after.applyAsFloat(applyAsFloat(t));
    }

    static FloatUnaryOperator identity() {
        return t -> t;
    }
}