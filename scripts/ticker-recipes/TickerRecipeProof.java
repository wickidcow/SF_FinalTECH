package proof;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.taraxacum.finaltech.FinalTechChanged;
import io.taraxacum.finaltech.setup.FinalTechItems;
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
