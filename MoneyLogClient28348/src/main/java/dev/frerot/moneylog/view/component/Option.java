package dev.frerot.moneylog.view.component;

import java.util.Objects;

public record Option<T>(T value, String label) {

    @Override
    public String toString() {
        return label;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Option<?> option && Objects.equals(value, option.value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }
}
