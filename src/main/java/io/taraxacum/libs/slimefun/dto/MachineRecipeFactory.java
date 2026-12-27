package io.taraxacum.libs.slimefun.dto;

import io.github.thebusybiscuit.slimefun4.utils.itemstack.ItemStackWrapper;
import io.taraxacum.libs.plugin.dto.AdvancedMachineRecipe;
import io.taraxacum.libs.plugin.dto.ItemAmountWrapper;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.abstractItems.MachineRecipe;

import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MachineRecipeFactory {
    private static volatile MachineRecipeFactory instance;
    private final Map<String, List<MachineRecipe>> recipeMap = new HashMap<>();
    private final Map<String, List<AdvancedMachineRecipe>> advancedRecipeMap = new HashMap<>();

    private MachineRecipeFactory() {

    }

    @Nonnull
    public static MachineRecipeFactory getInstance() {
        if (instance == null) {
            synchronized (MachineRecipeFactory.class) {
                if (instance == null) {
                    instance = new MachineRecipeFactory();
                }
            }
        }
        return instance;
    }

    @Nonnull
    public List<MachineRecipe> getRecipe(@Nonnull String id) {
        if (this.recipeMap.containsKey(id)) {
            return this.recipeMap.get(id);
        }
        List<MachineRecipe> machineRecipeList = new ArrayList<>();
        this.recipeMap.put(id, machineRecipeList);
        return machineRecipeList;
    }

    @Nonnull
    public List<AdvancedMachineRecipe> getAdvancedRecipe(@Nonnull String id) {
        if (this.advancedRecipeMap.containsKey(id)) {
            return this.advancedRecipeMap.get(id);
        } else if (this.recipeMap.containsKey(id)) {
            this.initAdvancedRecipeMap(id);
            return this.advancedRecipeMap.get(id);
        }
        return new ArrayList<>();
    }

    // Keep the first slot and its original stack amount. The wrapper tracks the
    // full required count separately, including requirements over one stack.
    static ItemAmountWrapper[] prepareStacks(@Nonnull ItemStack[] slots) {
        List<ItemAmountWrapper> prepared = new ArrayList<>(slots.length);
        for (ItemStack slot : slots) {
            if (ItemStackUtil.isItemNull(slot)) {
                continue;
            }
            // The read-only Slimefun view keeps its metadata outside the native stack.
            if (slot instanceof ItemStackWrapper) {
                slot = ItemStackUtil.cloneItem(slot);
            }
            ItemAmountWrapper match = null;
            for (ItemAmountWrapper existing : prepared) {
                // Paper unwraps the argument only once. The source may itself be
                // a Bukkit copy of a SlimefunItemStack, so let it delegate the call.
                if (slot.isSimilar(existing.getItemStack())) {
                    match = existing;
                    break;
                }
            }
            if (match == null) {
                prepared.add(ItemAmountWrapper.forRecipe(slot));
            } else {
                match.setAmount(Math.addExact(match.getAmount(), slot.getAmount()));
            }
        }
        return prepared.toArray(ItemAmountWrapper[]::new);
    }

    public void initAdvancedRecipeMap(@Nonnull String id) {
        List<MachineRecipe> machineRecipeList = this.recipeMap.get(id);
        if (machineRecipeList == null) {
            return;
        }
        List<AdvancedMachineRecipe> advancedMachineRecipeList = new ArrayList<>(machineRecipeList.size());
        for (MachineRecipe machineRecipe : machineRecipeList) {
            ItemAmountWrapper[] inputItems = prepareStacks(machineRecipe.getInput());

            AdvancedMachineRecipe.AdvancedRandomOutput[] advancedRandomOutputs;
            if (machineRecipe instanceof RandomMachineRecipe) {
                advancedRandomOutputs = new AdvancedMachineRecipe.AdvancedRandomOutput[((RandomMachineRecipe) machineRecipe).getRandomOutputs().length];
                RandomMachineRecipe.RandomOutput[] randomOutputs = ((RandomMachineRecipe) machineRecipe).getRandomOutputs();
                for (int i = 0; i < randomOutputs.length; i++) {
                    advancedRandomOutputs[i] = new AdvancedMachineRecipe.AdvancedRandomOutput(prepareStacks(randomOutputs[i].getOutputItem()), randomOutputs[i].getWeight());
                }
            } else {
                advancedRandomOutputs = new AdvancedMachineRecipe.AdvancedRandomOutput[1];
                advancedRandomOutputs[0] = new AdvancedMachineRecipe.AdvancedRandomOutput(prepareStacks(machineRecipe.getOutput()), 1);
            }

            advancedMachineRecipeList.add(new AdvancedMachineRecipe(inputItems, advancedRandomOutputs));
        }
        this.advancedRecipeMap.put(id, advancedMachineRecipeList);
    }
}
