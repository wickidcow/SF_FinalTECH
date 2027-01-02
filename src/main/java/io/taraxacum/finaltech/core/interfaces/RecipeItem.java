package io.taraxacum.finaltech.core.interfaces;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.core.attributes.RecipeDisplayItem;
import io.github.thebusybiscuit.slimefun4.core.guide.SlimefunGuide;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.taraxacum.finaltech.core.helper.Icon;
import io.taraxacum.finaltech.core.item.unusable.ReplaceableCard;
import io.taraxacum.finaltech.util.RecipeUtil;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import io.taraxacum.libs.slimefun.dto.MachineRecipeFactory;
import io.taraxacum.libs.slimefun.dto.RandomMachineRecipe;
import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.abstractItems.MachineRecipe;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A {@link SlimefunItem} that will show its working-recipe in {@link SlimefunGuide}.
 *
 * @author Final_ROOT
 * @since 1.0
 */
public interface RecipeItem extends RecipeDisplayItem {
    @Nonnull
    @Override
    default List<ItemStack> getDisplayRecipes() {
        List<ItemStack> displayRecipes = new ArrayList<>(this.getMachineRecipes().size() * 2);
        for (MachineRecipe recipe : this.getMachineRecipes()) {
            int inputLength = recipe.getInput().length;
            int outputLength = recipe instanceof RandomMachineRecipe ? ((RandomMachineRecipe) recipe).getAllOutput().length : recipe.getOutput().length;
            for (int i = 0; i < inputLength; i++) {
                displayRecipes.add(new ItemStack(recipe.getInput()[i]));
                if (i < inputLength - 1) {
                    displayRecipes.add(new ItemStack(Material.AIR));
                }
            }
            if (inputLength == 0) {
                displayRecipes.add(new ItemStack(Material.AIR));
            }
            for (int i = 0; i < outputLength; i++) {
                if (i != 0) {
                    displayRecipes.add(new ItemStack(Material.AIR));
                }
                displayRecipes.add(new ItemStack(recipe instanceof RandomMachineRecipe ? ((RandomMachineRecipe) recipe).getAllOutput()[i] : recipe.getOutput()[i]));
            }
        }
        return displayRecipes;
    }

    @Nonnull
    default List<MachineRecipe> getMachineRecipes() {
        return MachineRecipeFactory.getInstance().getRecipe(this.getId());
    }

    default void registerRecipe(@Nonnull MachineRecipe recipe) {
        this.getMachineRecipes().add(recipe);
    }

    @Deprecated
    default void registerRecipe(int seconds, @Nonnull ItemStack[] input, @Nonnull ItemStack[] output) {
        this.registerRecipe(new MachineRecipe(seconds, input, output));
    }

    default void registerRecipe(@Nonnull ItemStack input, @Nonnull ItemStack output) {
        this.registerRecipe(new MachineRecipe(0, new ItemStack[]{input}, new ItemStack[]{output}));
    }

    default void registerRecipe(@Nonnull ItemStack input, @Nonnull Material output) {
        this.registerRecipe(new MachineRecipe(0, new ItemStack[]{input}, new ItemStack[]{new ItemStack(output)}));
    }

    default void registerRecipe(@Nonnull Material input, @Nonnull ItemStack output) {
        this.registerRecipe(new MachineRecipe(0, new ItemStack[]{new ItemStack(input)}, new ItemStack[]{output}));
    }

    default void registerRecipe(@Nonnull Material input, @Nonnull Material output) {
        this.registerRecipe(new MachineRecipe(0, new ItemStack[]{new ItemStack(input)}, new ItemStack[]{new ItemStack(output)}));
    }

    default void registerRecipe(@Nonnull ItemStack[] input, @Nonnull ItemStack[] output) {
        this.registerRecipe(new MachineRecipe(0, input, output));
    }

    @Deprecated
    default void registerRecipe(int seconds, @Nonnull ItemStack input, @Nonnull ItemStack output) {
        this.registerRecipe(new MachineRecipe(seconds, new ItemStack[]{input}, new ItemStack[]{output}));
    }

    /**
     * register a {@link SlimefunItem} whit it's recipe as a {@link MachineRecipe}.
     * if the slimefun-item's recipe contains liquid-bucket(water bucket, lava bucket e.g.),
     * this method will also register another similar machine-recipe that replace liquid-bucket with {@link ReplaceableCard}
     */
    default void registerRecipeInCard(int seconds, @Nonnull SlimefunItem slimefunItem) {
        this.registerRecipeInCard(seconds, slimefunItem.getRecipe(), new ItemStack[]{slimefunItem.getRecipeOutput()});
    }

    default void registerRecipeInCard(int seconds, @Nonnull ItemStack[] input, @Nonnull ItemStack[] output) {
        List<ItemStack> outputs = null;
        // Merge the original grid directly. Only allocate a second grid when
        // a real substitution occurs. Both merges skip empty slots in order.
        ItemStack[] cardInputs = null;
        List<ItemStack> cardOutputs = null;
        ItemStack firstInput = null;
        int occupied = 0;
        int replacements = 0;
        for (int i = 0; i < input.length; i++) {
            ItemStack item = input[i];
            if (ItemStackUtil.isItemNull(item)) {
                continue;
            }
            if (occupied == 0) {
                firstInput = item;
            }
            occupied++;
            ReplaceableCard card = RecipeUtil.getReplaceableCard(item);
            if (card != null) {
                if (cardInputs == null) {
                    cardInputs = Arrays.copyOf(input, input.length, ItemStack[].class);
                    outputs = filterOutputs(output);
                    cardOutputs = new ArrayList<>(outputs);
                }
                replacements++;
                cardInputs[i] = card.getItem();
                if (card.getExtraSourceMaterial() != null) {
                    outputs.add(new ItemStack(card.getExtraSourceMaterial()));
                }
            }
        }

        // The first non-empty slot is cloned as-is by the merge. A sparse grid with
        // no second ingredient needs neither a list nor a second pass over its slots.
        ItemStack[] mergedInputs = occupied == 1
                ? new ItemStack[]{ItemStackUtil.cloneItem(firstInput, firstInput.getAmount())}
                : ItemStackUtil.calMergeItems(input);
        // Most recipes have a single ordinary output and no substitutions.
        // Keep the same independent copies without building a filtered list.
        ItemStack[] mergedOutputs;
        if (cardInputs == null && occupied > 0 && output.length == 1
                && !ItemStackUtil.isItemNull(output[0]) && output[0].getType() != Material.BUCKET) {
            mergedOutputs = new ItemStack[]{ItemStackUtil.cloneItem(output[0], output[0].getAmount())};
        } else {
            if (outputs == null) {
                outputs = filterOutputs(output);
            }
            if (replacements == occupied || (cardOutputs == null ? outputs : cardOutputs).isEmpty()) {
                this.registerRecipe(seconds, mergedInputs, ItemStackUtil.calMergeItems(output));
                return;
            }
            mergedOutputs = mergeOutputs(outputs);
        }
        // Even without substitutions, both entries are visible by index. Keep their order and
        // independent stacks, but compare and split the ingredients only once during startup.
        ItemStack[] alternateInputs = cardInputs == null ? copyStacks(mergedInputs)
                : ItemStackUtil.calMergeItems(cardInputs);
        ItemStack[] alternateOutputs = cardOutputs == null ? copyStacks(mergedOutputs)
                : mergeOutputs(cardOutputs);
        this.registerRecipe(seconds, mergedInputs, mergedOutputs);
        this.registerRecipe(seconds, alternateInputs, alternateOutputs);
    }

    private static List<ItemStack> filterOutputs(ItemStack[] output) {
        List<ItemStack> outputs = new ArrayList<>(output.length);
        for (ItemStack item : output) {
            if (!ItemStackUtil.isItemNull(item) && (item.getType() != Material.BUCKET
                    || !ItemStackUtil.isItemSimilar(item, new CustomItemStack(Material.BUCKET)))) {
                outputs.add(item);
            }
        }
        return outputs;
    }

    private static ItemStack[] mergeOutputs(List<ItemStack> filtered) {
        if (filtered.size() == 1) {
            ItemStack only = filtered.getFirst();
            return new ItemStack[]{ItemStackUtil.cloneItem(only, only.getAmount())};
        }
        return ItemStackUtil.calMergeItems(filtered).toArray(ItemStack[]::new);
    }

    private static ItemStack[] copyStacks(ItemStack[] stacks) {
        ItemStack[] copy = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) {
            copy[i] = ItemStackUtil.cloneItem(stacks[i]);
        }
        return copy;
    }

    /**
     * Register a {@link MachineRecipe} that will only be used to show info to player.
     *
     * @param item
     */
    default void registerDescriptiveRecipe(@Nonnull ItemStack item) {
        this.registerRecipe(new MachineRecipe(0, new ItemStack[]{item}, new ItemStack[]{ItemStackUtil.AIR}));
    }

    default void registerDescriptiveRecipe(@Nonnull String name, @Nonnull String... lore) {
        this.registerDescriptiveRecipe(new CustomItemStack(Material.BOOK, name, lore));
    }

    default void registerDescriptiveRecipe(@Nonnull ItemStack item, @Nonnull String name, @Nonnull String... lore) {
        this.registerRecipe(0, new CustomItemStack(Material.BOOK, name, lore), item);
    }

    default void registerBorder() {
        this.registerRecipe(0, Icon.BORDER_ICON, Icon.BORDER_ICON);
    }

    default void clearRecipe() {
        this.getMachineRecipes().clear();
    }

    default int getRegisterRecipeDelay() {
        return 1;
    }

    void registerDefaultRecipes();
}
