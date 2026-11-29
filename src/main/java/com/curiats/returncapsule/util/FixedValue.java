package com.curiats.returncapsule.util;

/** A config value that is fixed in code and no longer exposed to the config file. */
public final class FixedValue<T> {

    private final T value;

    public FixedValue(T value) {
        this.value = value;
    }

    public T get() {
        return this.value;
    }
}
