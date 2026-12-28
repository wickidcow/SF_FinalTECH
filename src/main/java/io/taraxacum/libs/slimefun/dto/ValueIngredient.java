package io.taraxacum.libs.slimefun.dto;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.taraxacum.libs.plugin.dto.ItemWrapper;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** One recipe group, used only for read-only value lookups during initialization. */
final class ValueIngredient {
    private final ItemStack stack;
    private final boolean borrowed;
    private ItemWrapper comparison;
    private Boolean repeatedMatch;
    private ItemStack unit;
    private int amount;

    private ValueIngredient(ItemStack source) {
        // Legacy resolves a SlimefunItemStack directly by ID. Its clone reapplies
        // textures and lore, which we only need when comparing distinct templates.
        // Preserve custom clone behavior for subclasses and wrapped stacks.
        borrowed = source.getClass() == SlimefunItemStack.class;
        stack = borrowed ? source : ItemStackUtil.cloneItem(source);
        amount = stack.getAmount();
    }

    static List<ValueIngredient> group(ItemStack[] recipe) {
        List<ValueIngredient> result = new ArrayList<>(recipe.length);
        slots:
        for (ItemStack source : recipe) {
            if (ItemStackUtil.isItemNull(source)) {
                continue;
            }
            ValueIngredient next = new ValueIngredient(source);
            for (ValueIngredient previous : result) {
                if (next.matches(previous)) {
                    previous.amount += source.getAmount();
                    continue slots;
                }
            }
            result.add(next);
        }
        return result;
    }

    private boolean matches(ValueIngredient other) {
        if (stack.getType() != other.stack.getType()) {
            return false;
        }
        if (borrowed && other.borrowed) {
            // A concrete Legacy clone retains or restores its own persistent ID.
            // Different IDs cannot pass the full container comparison. Equal IDs
            // alone say nothing about lore, other keys or custom stack behavior.
            var definition = (SlimefunItemStack) stack;
            if (!definition.getItemId().equals(((SlimefunItemStack) other.stack).getItemId())) {
                return false;
            }
            // Separate slots often contain independent copies of the same definition.
            // A full component match implies identical name and lore. The value table
            // still rejects non-string keys, even on otherwise identical stacks.
            if (stack == other.stack || stack.isSimilar(other.stack)) {
                if (other.repeatedMatch == null) {
                    other.repeatedMatch = other.matchesItself(definition);
                }
                return other.repeatedMatch;
            }
        }
        // Vanilla stacks are detached at construction. Restrict this shortcut to
        // ordinary Bukkit copies so a custom isSimilar implementation cannot decide
        // value grouping. A component mismatch still needs the legacy comparison.
        if (!borrowed && !other.borrowed && stack.getClass() == ItemStack.class
                && other.stack.getClass() == ItemStack.class && stack.isSimilar(other.stack)) {
            return stack == other.stack || hasOnlyStringKeys(stack);
        }
        return ItemStackUtil.isItemSimilar(comparison(), other.comparison());
    }

    private boolean matchesItself(SlimefunItemStack definition) {
        // Two copies of this very same definition have identical text. Check the
        // string-only container rule without rebuilding the skull profile.
        var data = definition.getPersistentDataContainer();
        var idKey = Slimefun.getItemDataService().getKey();
        if (data.has(idKey, PersistentDataType.STRING)
                && definition.getItemId().equals(data.get(idKey, PersistentDataType.STRING))) {
            return hasOnlyStringKeys(definition);
        }
        // Stale definitions need Legacy's normal ID repair on a detached copy.
        var meta = comparison().getItemMeta();
        return meta == null || ItemStackUtil.isContainerSame(meta, meta);
    }

    private static boolean hasOnlyStringKeys(ItemStack stack) {
        var data = stack.getPersistentDataContainer();
        for (var key : data.getKeys()) {
            if (!data.has(key, PersistentDataType.STRING)) {
                return false;
            }
        }
        return true;
    }

    private ItemWrapper comparison() {
        if (comparison == null) {
            comparison = new ItemWrapper(borrowed ? ItemStackUtil.cloneItem(stack) : stack);
        }
        return comparison;
    }

    int amount() {
        return amount;
    }

    ItemStack stack() {
        return stack;
    }

    ItemStack unit() {
        if (unit == null) {
            unit = stack.getAmount() == 1 ? stack : ItemStackUtil.cloneItem(stack, 1);
        }
        return unit;
    }
}
