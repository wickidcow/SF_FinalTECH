package proof;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.taraxacum.finaltech.FinalTechChanged;
import io.taraxacum.finaltech.setup.FinalTechItems;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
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
