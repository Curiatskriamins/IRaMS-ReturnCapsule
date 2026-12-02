package com.curiats.returncapsule.util;

public final class FixedValue<T> {
    private final T value;

    public FixedValue(T value) {
        this.value = value;
    }

    public T get() {
        return this.value;
    }
}
