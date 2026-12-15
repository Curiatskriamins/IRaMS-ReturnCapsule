package goblinbob.mobends.core.addon;

import java.util.function.Predicate;

public class AddonAnimationRegistry {
    public <E> void registerEntityBooleanReader(String name, Class<E> type, Predicate<? super E> reader) {
    }

    public <E> void registerEntityFloatReader(String name, Class<E> type, java.util.function.ToDoubleFunction<? super E> reader) {
    }
}
