package me.jellysquid.mods.lithium.common.world.chunk;

import java.util.function.Predicate;

public class LithiumHashPalette<T> {
    public T valueFor(int id) {
        return null;
    }

    public boolean hasAny(Predicate<T> predicate) {
        return false;
    }

    public int idFor(T value) {
        return 0;
    }
}
