package proof;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import io.taraxacum.libs.slimefun.dto.ItemValueTable;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Disposable Java server test only. Never bundle this class with the addon. */
public final class ValueProof extends JavaPlugin {
    @Override
    public void onEnable() {
        checkFixture();
        getServer().getScheduler().runTaskLater(this, this::compare, 200L);
    }

    private void checkFixture() {
        if (!Boolean.getBoolean("finaltech.disposable") || !"127.0.0.1".equals(getServer().getIp())
                || !getServer().hasWhitelist() || !getServer().getOnlinePlayers().isEmpty()) {
            throw new IllegalStateException("An empty, whitelisted loopback fixture is required");
        }
    }

    private static Map<?, ?> values(Object table, String name) throws ReflectiveOperationException {
        Field field = table.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return (Map<?, ?>) field.get(table);
    }

    private void checkRepeatedTemplate() throws ReflectiveOperationException {
        var group = Class.forName("io.taraxacum.libs.slimefun.dto.ValueIngredient")
                .getDeclaredMethod("group", ItemStack[].class);
        group.setAccessible(true);
        var stack = new SlimefunItemStack("FINALTECH_VALUATION_FIXTURE", new ItemStack(Material.STONE, 3));
        ItemStack[] repeated = {stack, null, stack, stack};
        var combined = (List<?>) group.invoke(null, (Object) repeated);
        if (ItemStackUtil.calItemListWithAmount(repeated).size() != 1 || combined.size() != 1
                || stack.getAmount() != 3) {
            throw new IllegalStateException("Simple repeated template did not group");
        }
        var amount = combined.getFirst().getClass().getDeclaredMethod("amount");
        amount.setAccessible(true);
        if (!Integer.valueOf(9).equals(amount.invoke(combined.getFirst()))) {
            throw new IllegalStateException("Incorrect grouped amount");
        }
        var copy = stack.clone();
        copy.setAmount(4);
        var originalBytes = stack.serializeAsBytes();
        var copyBytes = copy.serializeAsBytes();
        var separate = (List<?>) group.invoke(null, (Object) new ItemStack[]{stack, copy, copy.clone()});
        if (separate.size() != 1 || !Integer.valueOf(11).equals(amount.invoke(separate.getFirst()))
                || !java.util.Arrays.equals(originalBytes, stack.serializeAsBytes())
                || !java.util.Arrays.equals(copyBytes, copy.serializeAsBytes())) {
            throw new IllegalStateException("Independent definitions changed amount or source bytes");
        }
        var renamed = stack.clone();
        renamed.editMeta(meta -> meta.displayName(net.kyori.adventure.text.Component.text("Different")));
        var lore = stack.clone();
        lore.editMeta(meta -> meta.lore(List.of(net.kyori.adventure.text.Component.text("Keep me"))));
        var text = (List<?>) group.invoke(null, (Object) new ItemStack[]{stack, renamed, lore});
        if (text.size() != 3) {
            throw new IllegalStateException("Name or lore mismatch was ignored");
        }
        var different = new SlimefunItemStack("FINALTECH_OTHER_FIXTURE", new ItemStack(Material.STONE, 3));
        var changed = (SlimefunItemStack) stack.clone();
        var custom = changed.getItemMeta();
        custom.getPersistentDataContainer().set(new NamespacedKey(this, "extra"), PersistentDataType.STRING, "keep");
        changed.setItemMeta(custom);
        var stale = (SlimefunItemStack) stack.clone();
        var missing = stale.getItemMeta();
        missing.getPersistentDataContainer().remove(Slimefun.getItemDataService().getKey());
        stale.setItemMeta(missing);
        ItemStack[] mixed = {stack, different, changed, stale, stale};
        var groups = (List<?>) group.invoke(null, (Object) mixed);
        if (ItemStackUtil.calItemListWithAmount(mixed).size() != 3 || groups.size() != 3
                || !Integer.valueOf(9).equals(amount.invoke(groups.getFirst()))
                || !Integer.valueOf(3).equals(amount.invoke(groups.get(1)))
                || !Integer.valueOf(3).equals(amount.invoke(groups.get(2)))
                || stale.getPersistentDataContainer().has(Slimefun.getItemDataService().getKey())) {
            throw new IllegalStateException("Distinct IDs, extra metadata or detached ID repair changed");
        }
        ItemStack[] missingOnly = {stale, stale};
        var repaired = (List<?>) group.invoke(null, (Object) missingOnly);
        if (repaired.size() != 1 || !Integer.valueOf(6).equals(amount.invoke(repaired.getFirst()))
                || stale.getPersistentDataContainer().has(Slimefun.getItemDataService().getKey())) {
            throw new IllegalStateException("Repeated stale template changed");
        }
        var key = new NamespacedKey(this, "integer");
        var metadata = stack.getItemMeta();
        metadata.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, 17);
        stack.setItemMeta(metadata);
        int expected = ItemStackUtil.calItemListWithAmount(repeated).size();
        var actual = (List<?>) group.invoke(null, (Object) repeated);
        if (expected != 3 || actual.size() != expected || stack.getAmount() != 3
                || !Integer.valueOf(17).equals(stack.getItemMeta().getPersistentDataContainer()
                        .get(key, PersistentDataType.INTEGER))) {
            throw new IllegalStateException("Repeated template grouped despite a non-string key");
        }
        var vanilla = new ItemStack(Material.STONE, 2);
        vanilla.editMeta(meta -> meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, 17));
        for (ItemStack template : List.of(stack, vanilla)) {
            var independent = (List<?>) group.invoke(null, (Object) new ItemStack[]{template, template.clone()});
            if (independent.size() != 2) {
                throw new IllegalStateException("Independent copies with integer keys must remain separate");
            }
        }
        getLogger().info("COMPARISON MATCH repeated template with integer metadata");
    }

    private void compare() {
        checkFixture();
        try {
            checkRepeatedTemplate();
            var amounts = new IdentityHashMap<ItemStack, Integer>();
            List<SlimefunItem> items = Slimefun.getRegistry().getAllSlimefunItems();
            for (SlimefunItem entry : items) {
                for (ItemStack stack : entry.getRecipe()) {
                    if (stack != null) {
                        amounts.put(stack, stack.getAmount());
                    }
                }
            }
            if (amounts.isEmpty() || items.size() != Integer.getInteger("finaltech.expectedItems", -1)) {
                throw new IllegalStateException("Missing or unexpected registry entries");
            }
            var ctor = ItemValueTable.class.getDeclaredConstructor();
            ctor.setAccessible(true);
            ItemValueTable candidate = ctor.newInstance();
            BaselineTable baseline = BaselineTable.getInstance();
            boolean oldFirst = Boolean.getBoolean("finaltech.baselineFirst");
            getLogger().info("COMPARISON START recipes=" + items.size() + " stacks=" + amounts.size());
            if (oldFirst) {
                measure("baseline", baseline::init);
            }
            measure("candidate", candidate::init);
            if (!oldFirst) {
                measure("baseline", baseline::init);
            }

            for (String field : List.of("itemInputValueMap", "itemOutputValueMap", "valueItemListOutputMap")) {
                var reference = values(baseline, field);
                if (reference.isEmpty() || !reference.equals(values(candidate, field))
                        || !reference.equals(values(ItemValueTable.getInstance(), field))) {
                    throw new IllegalStateException("Value mismatch in " + field);
                }
                getLogger().info("COMPARISON MATCH " + field + " entries=" + reference.size());
            }
            amounts.forEach((stack, original) -> {
                if (stack.getAmount() != original) {
                    throw new IllegalStateException("Changed recipe amount");
                }
            });
            getLogger().info("COMPARISON PASS original amounts unchanged");
        } catch (ReflectiveOperationException | RuntimeException failure) {
            getLogger().severe("COMPARISON FAIL " + failure);
            throw new IllegalStateException(failure);
        }
    }

    private void measure(String name, Runnable init) {
        long start = System.nanoTime();
        init.run();
        getLogger().info("COMPARISON " + name + "-ms=" + (System.nanoTime() - start) / 1_000_000);
    }
}
