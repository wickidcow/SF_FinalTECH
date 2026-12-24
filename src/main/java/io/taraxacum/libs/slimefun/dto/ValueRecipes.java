package io.taraxacum.libs.slimefun.dto;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Short-lived memoization for a single synchronous value-table initialization. */
final class ValueRecipes<T, V> {
    private final Map<T, List<V>> ingredients = new IdentityHashMap<>();
    private final Map<T, Integer> amounts = new IdentityHashMap<>();
    private final Function<T, List<V>> group;
    private final ToIntFunction<T> output;

    ValueRecipes(Function<T, List<V>> group, ToIntFunction<T> output) {
        this.group = group;
        this.output = output;
    }

    List<V> ingredients(T item) {
        return ingredients.computeIfAbsent(item, group);
    }

    int outputAmount(T item) {
        return amounts.computeIfAbsent(item, output::applyAsInt);
    }
}
