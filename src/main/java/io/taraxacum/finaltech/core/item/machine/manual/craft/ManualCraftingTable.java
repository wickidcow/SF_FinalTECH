package io.taraxacum.finaltech.core.item.machine.manual.craft;

import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import io.taraxacum.libs.slimefun.compat.LegacyRecipeApiCompat;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

public class ManualCraftingTable extends AbstractManualCraftMachine {
    public ManualCraftingTable(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void registerDefaultRecipes() {
        Iterator<Recipe> recipeIterator = this.getAddon().getJavaPlugin().getServer().recipeIterator();
        while (recipeIterator.hasNext()) {
            Recipe next = recipeIterator.next();
            ItemStack[] input = representativeInputs(next);
            if (input != null) {
                this.registerRecipeInCard(0, input, new ItemStack[]{next.getResult()});
            }
        }
    }

    @Nullable
    private static ItemStack[] representativeInputs(Recipe recipe) {
        // Bukkit copies the choices on each read. Preserve one entry per shaped
        // symbol or shapeless ingredient, in the order supplied by that copy.
        Collection<RecipeChoice> choices;
        if (recipe instanceof ShapedRecipe shaped) {
            choices = shaped.getChoiceMap().values();
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            choices = shapeless.getChoiceList();
        } else {
            return null;
        }

        List<ItemStack> input = new ArrayList<>(choices.size());
        for (RecipeChoice choice : choices) {
            ItemStack item = LegacyRecipeApiCompat.getRepresentativeIngredient(choice);
            if (!ItemStackUtil.isItemNull(item)) {
                input.add(item);
            }
        }
        return ItemStackUtil.getItemArray(input);
    }
}
