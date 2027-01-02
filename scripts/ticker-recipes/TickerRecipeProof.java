package proof;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.utils.itemstack.ItemStackWrapper;
import io.taraxacum.finaltech.FinalTechChanged;
import io.taraxacum.finaltech.core.interfaces.RecipeItem;
import io.taraxacum.finaltech.setup.FinalTechItems;
import io.taraxacum.libs.plugin.dto.ItemAmountWrapper;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;

/** Observe the real, default delayed setup once on an empty disposable Paper server. */
public final class TickerRecipeProof extends JavaPlugin {
    @Override
    public void onEnable() {
        try {
            requireFixture();
            checkRecipeMerging();
            checkCardVariants();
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
        var plain = new ItemStack(Material.STONE, 2);
        var prepared = ItemAmountWrapper.forRecipe(plain);
        prepared.getItemStack().editMeta(meta -> meta.getPersistentDataContainer()
                .set(stock, PersistentDataType.INTEGER, 1));
        if (prepared.hasItemMeta() || plain.hasItemMeta() || !prepared.getItemStack().hasItemMeta()) {
            throw new IllegalStateException("Originally plain recipe acquired another stack's metadata");
        }
        var first = new ItemStack(Material.PAPER, 2);
        first.editMeta(m -> m.getPersistentDataContainer().set(stock, PersistentDataType.LONG, 91L));
        var readFirst = ItemAmountWrapper.forRecipe(first);
        var replaced = ItemAmountWrapper.forRecipe(first);
        replaced.setItemStack(plain);
        var originalMeta = readFirst.getItemMeta();
        var exposed = readFirst.getItemStack();
        exposed.editMeta(m -> m.getPersistentDataContainer().remove(stock));
        if (exposed != readFirst.getItemStack() || !first.getItemMeta().equals(originalMeta)
                || !originalMeta.equals(readFirst.getItemMeta()) || !originalMeta.equals(replaced.getItemMeta())
                || replaced.getItemStack() != plain) {
            throw new IllegalStateException("Reading metadata first or replacing the stack lost the snapshot");
        }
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
        var key = new NamespacedKey(this, "stock");
        var plain = new ItemStack(Material.PAPER, 3);
        var tagged = new ItemStack(Material.PAPER, 62);
        tagged.editMeta(meta -> meta.getPersistentDataContainer().set(key, PersistentDataType.LONG, 7L));
        var extra = tagged.clone();
        extra.setAmount(5);
        var view = ItemStackWrapper.wrap(extra);
        ItemStack[] mixed = {plain, tagged, view};
        for (var result : new ItemStack[][] {ItemStackUtil.calMergeItems(mixed),
                ItemStackUtil.calMergeItems(Arrays.asList(mixed)).toArray(ItemStack[]::new)}) {
            if (result.length != 3 || !result[0].equals(plain)
                    || !result[1].isSimilar(tagged) || result[1].getAmount() != 64
                    || !result[2].isSimilar(tagged) || result[2].getAmount() != 3) {
                throw new AssertionError("Wrapped input merged with plain stock or lost metadata at a split");
            }
            result[2].setAmount(1);
            if (view.getAmount() != 5 || tagged.getAmount() != 62 || extra.getAmount() != 5) {
                throw new AssertionError("Wrapped merge changed a source item");
            }
        }
        getLogger().info("RECIPE_MERGE_PASS distinct components, split counts and independent results");
    }

    private static final class TestRecipes implements RecipeItem {
        final List<MachineRecipe> recipes = new ArrayList<>();

        @Override public String getId() { return "DISPOSABLE_CARD_PROBE"; }
        @Override public List<MachineRecipe> getMachineRecipes() { return recipes; }
        @Override public void registerDefaultRecipes() {}
    }

    private void checkCardVariants() {
        TestRecipes capture = new TestRecipes();
        var key = new NamespacedKey(this, "identity");
        var paper = new ItemStack(Material.PAPER, 61);
        paper.editMeta(meta -> meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, 1));
        var more = paper.clone();
        more.setAmount(5);
        var different = more.clone();
        different.editMeta(meta -> meta.getPersistentDataContainer().set(key, PersistentDataType.LONG, 1L));
        var product = new ItemStack(Material.BOOK, 3);
        var view = ItemStackWrapper.wrap(different);
        var empty = new ItemStack(Material.PAPER);
        empty.setAmount(0);
        ItemStack[] single = {new ItemStack(Material.AIR), null, view, null, empty};
        capture.registerRecipeInCard(7, single, new ItemStack[]{product});
        if (capture.recipes.size() != 2 || single[2] != view
                || !Arrays.equals(capture.recipes.getFirst().getInput(), new ItemStack[]{different})
                || !Arrays.equals(capture.recipes.getLast().getInput(), new ItemStack[]{different})) {
            throw new AssertionError("Sparse single input lost typed metadata, amount or recipe index");
        }
        capture.recipes.getFirst().getInput()[0].setAmount(1);
        if (view.getAmount() != 5 || !capture.recipes.getLast().getInput()[0].equals(different)) {
            throw new AssertionError("Sparse card inputs shared a mutable stack");
        }
        capture.recipes.clear();
        capture.registerRecipeInCard(7, new ItemStack[]{null, paper, more, different}, new ItemStack[]{product});
        if (capture.recipes.size() != 2) throw new AssertionError("Single output lost its second index");
        var normal = capture.recipes.getFirst();
        var alternate = capture.recipes.getLast();
        normal.getOutput()[0].setAmount(1);
        normal.getInput()[0].setAmount(1);
        if (!alternate.getOutput()[0].equals(product) || product.getAmount() != 3
                || alternate.getInput().length != 3 || alternate.getInput()[0].getAmount() != 64
                || alternate.getInput()[1].getAmount() != 2 || !alternate.getInput()[2].equals(different)
                || normal.getTicks() != 14 || alternate.getTicks() != 14 || paper.getAmount() != 61) {
            throw new AssertionError("Single output recipe lost ordering, components or independent stacks");
        }
        capture.recipes.clear();
        var bucket = new ItemStack(Material.BUCKET);
        capture.registerRecipeInCard(7, new ItemStack[]{paper, different, null, more}, new ItemStack[]{product, bucket});
        if (capture.recipes.size() != 2) throw new AssertionError("Ordinary card recipe count changed");
        for (MachineRecipe recipe : capture.recipes) {
            ItemStack[] input = recipe.getInput();
            if (input.length != 3 || input[0].getAmount() != 64 || !input[0].isSimilar(paper)
                    || !different.equals(input[1]) || input[2].getAmount() != 2 || !input[2].isSimilar(more)
                    || recipe.getOutput().length != 1 || !product.equals(recipe.getOutput()[0])) {
                throw new AssertionError("Card ingredient order, metadata, amount or output changed");
            }
        }
        capture.recipes.get(0).getInput()[0].setAmount(1);
        capture.recipes.get(0).getOutput()[0].setAmount(1);
        if (capture.recipes.get(1).getInput()[0].getAmount() != 64
                || capture.recipes.get(1).getOutput()[0].getAmount() != 3
                || paper.getAmount() != 61 || product.getAmount() != 3) {
            throw new AssertionError("Card recipes share mutable stacks");
        }
        capture.recipes.clear();
        var water = new ItemStack(Material.WATER_BUCKET);
        capture.registerRecipeInCard(7, new ItemStack[]{paper, water, different}, new ItemStack[]{product, bucket});
        if (capture.recipes.size() != 2
                || !Arrays.equals(capture.recipes.get(0).getInput(), new ItemStack[]{paper, water, different})
                || !Arrays.equals(capture.recipes.get(0).getOutput(), new ItemStack[]{product, bucket})
                || !Arrays.equals(capture.recipes.get(1).getInput(),
                        new ItemStack[]{paper, FinalTechItems.WATER_CARD.getItem(), different})
                || !Arrays.equals(capture.recipes.get(1).getOutput(), new ItemStack[]{product})) {
            throw new AssertionError("Water card substitutions or bucket returns changed");
        }
        capture.recipes.clear();
        capture.registerRecipeInCard(7, new ItemStack[]{water}, new ItemStack[]{bucket});
        if (capture.recipes.size() != 1 || !water.equals(capture.recipes.get(0).getInput()[0])
                || !bucket.equals(capture.recipes.get(0).getOutput()[0])) {
            throw new AssertionError("Single bucket recipe changed");
        }
        capture.recipes.clear();
        ItemStack[] sparse = {null, paper, water, new ItemStack(Material.AIR), water, different};
        capture.registerRecipeInCard(7, sparse, new ItemStack[]{null, product});
        var doubleCard = ItemStackUtil.cloneItem(FinalTechItems.WATER_CARD.getItem());
        doubleCard.setAmount(2);
        if (capture.recipes.size() != 2 || sparse[2] != water || sparse[4] != water
                || !Arrays.equals(capture.recipes.get(0).getInput(), new ItemStack[]{paper, water, water, different})
                || !Arrays.equals(capture.recipes.get(0).getOutput(), new ItemStack[]{product, new ItemStack(Material.BUCKET, 2)})
                || !Arrays.equals(capture.recipes.get(1).getInput(), new ItemStack[]{paper, doubleCard, different})
                || !Arrays.equals(capture.recipes.get(1).getOutput(), new ItemStack[]{product})) {
            throw new AssertionError("Sparse grid, repeated water cards or bucket returns changed");
        }
        getLogger().info("CARD_VARIANTS_PASS ordered, independent, typed and bucket returns intact");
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
            checkCardVariants();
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
