package hu.malaclord.shire.client.util;

import java.util.Objects;

public class Couple<T> {
    public final T left;
    public final T right;

    public static <T> Couple<T> create(T left, T right) {
        return new Couple<>(left, right);
    }

    private Couple(T left, T right) {
        this.left = left;
        this.right = right;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Couple<?> couple = (Couple<?>) o;
        return Objects.equals(left, couple.left) && Objects.equals(right, couple.right);
    }

    @Override
    public int hashCode() {
        return Objects.hash(left, right);
    }
}
