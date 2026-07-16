package hu.malaclord.shire.client.util;

import java.util.Objects;

public class Tuple<L, R> {
    public final L left;
    public final R right;

    public static <L, R> Tuple<L, R> create(L left, R right) {
        return new Tuple<>(left, right);
    }

    public Tuple(L left, R right) {
        this.left = left;
        this.right = right;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Tuple<?, ?> couple = (Tuple<?, ?>) o;
        return Objects.equals(left, couple.left) && Objects.equals(right, couple.right);
    }

    @Override
    public int hashCode() {
        return Objects.hash(left, right);
    }
}
