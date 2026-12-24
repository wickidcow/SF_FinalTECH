package io.taraxacum.libs.slimefun.dto;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ValueRecipesTest {
    @Test
    void sameInstanceReusesGroupingAndResolvesOutputOnlyOnDemand() {
        AtomicInteger grouped = new AtomicInteger();
        AtomicInteger outputs = new AtomicInteger();
        ValueRecipes<Object, Integer> pass = new ValueRecipes<>(item -> {
            grouped.incrementAndGet();
            return List.of(27);
        }, item -> {
            outputs.incrementAndGet();
            return 3;
        });
        Object item = new Object();
        var input = pass.ingredients(item);
        assertSame(input, pass.ingredients(item));
        assertEquals(1, grouped.get());
        assertEquals(0, outputs.get());
        assertEquals(9, pass.ingredients(item).getFirst() / pass.outputAmount(item));
        assertEquals(3, pass.outputAmount(item));
        assertEquals(1, outputs.get());
        assertEquals(27, input.getFirst());
    }

    @Test
    void equalKeysAndSeparatePassesCannotShareRecipeData() {
        String first = new String("same-id");
        String other = new String("same-id");
        ValueRecipes<String, Integer> pass = new ValueRecipes<>(item -> List.of(1),
                item -> item == first ? 2 : 5);
        assertNotSame(pass.ingredients(first), pass.ingredients(other));
        assertEquals(2, pass.outputAmount(first));
        assertEquals(5, pass.outputAmount(other));
        ValueRecipes<String, Integer> later = new ValueRecipes<>(item -> List.of(), item -> 7);
        assertTrue(later.ingredients(first).isEmpty());
        assertEquals(7, later.outputAmount(first));
    }

    @Test
    void failedComputationCannotPoisonTheNextLookup() {
        AtomicInteger attempts = new AtomicInteger();
        ValueRecipes<String, Integer> pass = new ValueRecipes<>(item -> {
            if (attempts.getAndIncrement() == 0) {
                throw new IllegalStateException("unavailable");
            }
            return List.of();
        }, item -> 1);
        assertThrows(IllegalStateException.class, () -> pass.ingredients("recipe"));
        assertTrue(pass.ingredients("recipe").isEmpty());
        assertEquals(2, attempts.get());
    }
}
