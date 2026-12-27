package proof;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.utils.itemstack.ItemStackWrapper;
import io.taraxacum.finaltech.FinalTechChanged;
import io.taraxacum.finaltech.setup.FinalTechItems;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import io.taraxacum.libs.slimefun.dto.AdvancedCraft;
import io.taraxacum.libs.slimefun.dto.MachineRecipeFactory;
import io.taraxacum.libs.slimefun.dto.RandomMachineRecipe;
import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.abstractItems.MachineRecipe;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Arrays;
import java.util.logging.Level;

/** Observe the real, default delayed setup once on an empty disposable Paper server. */
public final class TickerRecipeProof extends JavaPlugin {
    @Override
    public void onEnable() {
        try {
            requireFixture();
            checkRecipeMerging();
            checkAdvancedInputs();
            if (FinalTechItems.NORMAL_STORAGE_UNIT.getBlockTicker() == null) {
                throw new IllegalStateException("Expected the original storage ticker before delayed setup");
            }
            long seed = savedSeed();
            ItemStack ingredient = FinalTechItems.BUG.getValidItem();
            byte[] snapshot = ingredient.serializeAsBytes();
            getServer().getScheduler().runTaskLater(this, () -> check(seed, ingredient, snapshot), 100L);
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "TICKER_RECIPES_FAIL fixture", e);
        }
    }

    private void checkAdvancedInputs() {
        var stock = new NamespacedKey("fixture", "stock");
        var first = new ItemStack(Material.PAPER, 2);
        first.editMeta(m -> m.getPersistentDataContainer().set(stock, PersistentDataType.LONG, 91L));
        var second = first.clone();
        second.setAmount(3);
        var changed = first.clone();
        changed.editMeta(m -> m.getPersistentDataContainer().set(stock, PersistentDataType.INTEGER, 91));
        var factory = MachineRecipeFactory.getInstance();
        String id = "TICKER_TEST_ADVANCED_RECIPE";
        var originals = factory.getRecipe(id);
        if (!originals.isEmpty()) throw new IllegalStateException("Unexpected fixture recipe");
        try {
            originals.add(new MachineRecipe(5, new ItemStack[] {first, second, changed},
                    new ItemStack[] {new ItemStack(Material.DIAMOND)}));
            var definition = new SlimefunItemStack("FINALTECH_PROBE_STOCK", first);
            var nested = new ItemStack(definition);
            var view = ItemStackWrapper.wrap(definition);
            var weighted = new RandomMachineRecipe.RandomOutput(new ItemStack[] {definition, nested, view}, 7);
            originals.add(new RandomMachineRecipe(new ItemStack[] {view, nested},
                    new RandomMachineRecipe.RandomOutput[] {weighted}));
            factory.initAdvancedRecipeMap(id);
            var recipes = factory.getAdvancedRecipe(id);
            var wrapped = recipes.get(1);
            var result = wrapped.getOutputs()[0];
            if (wrapped.getInput().length != 1 || wrapped.getInput()[0].getAmount() != 4
                    || result.getWeight() != 7 || result.getOutputItem().length != 1
                    || result.getOutputItem()[0].getAmount() != 6
                    || !definition.isSimilar(result.getOutputItem()[0].getItemStack())
                    || !definition.isSimilar(ItemStackUtil.cloneItem(view, 3))
                    || view.getAmount() != 2 || nested.getAmount() != 2) {
                throw new IllegalStateException("Wrapped recipe count, components or weight changed");
            }
            var inputs = recipes.getFirst().getInput();
            if (inputs.length != 2 || inputs[0].getAmount() != 5 || inputs[1].getAmount() != 2) {
                throw new IllegalStateException("Incorrect typed stock grouping");
            }
            first.setAmount(5);
            var inventory = getServer().createInventory(null, 9);
            inventory.setItem(0, first);
            inventory.setItem(1, first.clone());
            int[] slots = {0, 1};
            if (AdvancedCraft.craftAsc(inventory, slots, recipes, 1, 0) != null
                    || AdvancedCraft.craftDesc(inventory, slots, recipes, 1, 0) != null) {
                throw new IllegalStateException("One stock variant satisfied two distinct requirements");
            }
            inventory.setItem(1, changed);
            var asc = AdvancedCraft.craftAsc(inventory, slots, recipes, 1, 0);
            var desc = AdvancedCraft.craftDesc(inventory, slots, recipes, 1, 0);
            if (asc == null || desc == null || asc.getMatchCount() != 1 || desc.getMatchCount() != 1
                    || inventory.getItem(0).getAmount() != 5 || inventory.getItem(1).getAmount() != 2) {
                throw new IllegalStateException("Exact planning changed quantities or rejected an ingredient");
            }
            first.editMeta(m -> m.getPersistentDataContainer().remove(stock));
            inputs[0].getItemStack().editMeta(m -> m.getPersistentDataContainer().remove(stock));
            if (!Long.valueOf(91L).equals(inputs[0].getItemMeta().getPersistentDataContainer()
                    .get(stock, PersistentDataType.LONG))) {
                throw new IllegalStateException("Metadata snapshot aliased a mutable stack");
            }
            inputs[1].newWrap(new ItemStack(Material.STONE), 3);
            if (inputs[1].hasItemMeta() || inputs[1].getAmount() != 3) {
                throw new IllegalStateException("Previous metadata survived newWrap");
            }
            getLogger().info("ADVANCED_INPUTS_PASS strict components, amounts, both search directions");
        } finally {
            originals.clear();
            factory.initAdvancedRecipeMap(id);
        }
    }

    private void checkRecipeMerging() {
        ItemStack first = new ItemStack(Material.STONE, 62);
        ItemStack distinct = new ItemStack(Material.STONE, 3);
        distinct.editMeta(meta -> meta.setUnbreakable(true));
        ItemStack more = new ItemStack(Material.STONE, 7);
        ItemStack[] slots = {first, null, distinct, new ItemStack(Material.AIR), more};
        for (ItemStack[] merged : new ItemStack[][] {
                ItemStackUtil.calMergeItems(slots),
                ItemStackUtil.calMergeItems(Arrays.asList(slots)).toArray(ItemStack[]::new)}) {
            if (merged.length != 3 || !merged[0].isSimilar(first) || merged[0].getAmount() != 64
                    || !merged[1].equals(distinct) || !merged[2].isSimilar(more) || merged[2].getAmount() != 5) {
                throw new IllegalStateException("Recipe components, order or split amounts changed");
            }
            for (ItemStack result : merged) {
                result.setAmount(1);
            }
            if (first.getAmount() != 62 || distinct.getAmount() != 3 || more.getAmount() != 7
                    || !distinct.getItemMeta().isUnbreakable()) {
                throw new IllegalStateException("Recipe merge modified a source slot");
            }
        }
        getLogger().info("RECIPE_MERGE_PASS distinct components, split counts and independent results");
    }

    private void requireFixture() {
        if (!Boolean.getBoolean("finaltech.disposable") || !"127.0.0.1".equals(getServer().getIp())
                || !getServer().hasWhitelist() || !getServer().getOnlinePlayers().isEmpty()) {
            throw new IllegalStateException("An empty, whitelisted loopback fixture is required");
        }
    }

    private long savedSeed() throws Exception {
        var config = new YamlConfiguration();
        config.load(new File(FinalTechChanged.getInstance().getDataFolder(), "config.yml"));
        Object value = config.get("valid-item-seed");
        if (!(value instanceof Long || value instanceof Integer)) {
            throw new IllegalStateException("Expected an existing numeric validation seed");
        }
        return ((Number) value).longValue();
    }

    private void check(long seed, ItemStack ingredient, byte[] snapshot) {
        try {
            requireFixture();
            checkRecipeMerging();
            checkAdvancedInputs();
            if (FinalTechItems.NORMAL_STORAGE_UNIT.getBlockTicker() != null) {
                throw new AssertionError("Default ticker adjustment did not run");
            }
            if (seed != savedSeed()) {
                throw new AssertionError("Registering tickers changed the saved validation seed");
            }
            // Deliberately render a real recipe here, once, outside ticker registration.
            boolean displayed = FinalTechItems.BASIC_LOGIC_FACTORY.getDisplayRecipes().stream()
                    .anyMatch(cell -> SlimefunItem.getByItem(cell) == FinalTechItems.BUG
                            && FinalTechItems.BUG.verifyItem(cell));
            if (!displayed || !FinalTechItems.BUG.verifyItem(ingredient)
                    || !Arrays.equals(snapshot, ingredient.serializeAsBytes()) || seed != savedSeed()) {
                throw new AssertionError("Guide, item verification, ingredient bytes or saved seed changed");
            }
            getLogger().info("TICKER_RECIPES_PASS ticker adjusted, guide ingredient verified, item and seed unchanged");
        } catch (Exception | AssertionError e) {
            getLogger().log(Level.SEVERE, "TICKER_RECIPES_FAIL", e);
        }
    }
}
