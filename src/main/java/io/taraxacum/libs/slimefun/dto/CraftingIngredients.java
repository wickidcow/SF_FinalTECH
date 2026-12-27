package io.taraxacum.libs.slimefun.dto;

import io.github.thebusybiscuit.slimefun4.utils.SlimefunUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import io.taraxacum.libs.plugin.dto.ItemWrapper;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import org.bukkit.inventory.ItemStack;

/** Only for recipe inputs. Stored stacks and live slot snapshots still need exact comparisons. */
final class CraftingIngredients {
    private static final MethodHandle OVERRIDE = findOverride();

    private CraftingIngredients() {}

    // Released cores without the optional hook retain the addon's original comparison.
    private static MethodHandle findOverride() {
        try {
            return MethodHandles.publicLookup().findStatic(SlimefunUtils.class, "getCraftingIngredientOverride",
                MethodType.methodType(Boolean.class, ItemStack.class, ItemStack.class, boolean.class));
        } catch (NoSuchMethodException | IllegalAccessException unavailable) {
            return null;
        }
    }

    static boolean matches(ItemWrapper wrapped, ItemStack expected) {
        ItemStack actual = wrapped.getItemStack();
        if (OVERRIDE != null && actual != null && expected != null && actual.getType() == expected.getType()) {
            try {
                Boolean decision = (Boolean) OVERRIDE.invokeExact(actual, expected, true);
                if (decision != null) {
                    return decision;
                }
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("Cannot check crafting ingredient", failure);
            }
        }
        return ItemStackUtil.isItemSimilar(expected, wrapped);
    }
}
