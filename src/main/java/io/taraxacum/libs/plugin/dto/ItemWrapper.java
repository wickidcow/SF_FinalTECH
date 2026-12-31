package io.taraxacum.libs.plugin.dto;

import io.github.thebusybiscuit.slimefun4.utils.itemstack.ItemStackWrapper;
import io.taraxacum.libs.plugin.util.ItemStackUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
 
public class ItemWrapper {
    public static final ItemStack AIR = new ItemStack(Material.AIR);
    @Nonnull
    private ItemStack itemStack;
    @Nullable
    private ItemMeta itemMeta;
    @Nullable
    private volatile ItemStack pendingMeta;

    // forRecipe has already detached this stack from the recipe source. Keep it
    // private until the first metadata read or the first mutable stack access.
    final void deferRecipeMeta() {
        this.pendingMeta = this.itemStack;
    }

    private synchronized void separateRecipeMeta() {
        if (this.pendingMeta == this.itemStack) {
            this.pendingMeta = this.itemStack.clone();
        }
    }

    private synchronized void resolveRecipeMeta() {
        ItemStack snapshot = this.pendingMeta;
        if (snapshot != null) {
            this.itemMeta = snapshot.hasItemMeta() ? snapshot.getItemMeta() : null;
            this.pendingMeta = null;
        }
    }

    public ItemWrapper() {
        this.itemStack = AIR;
    }

    public ItemWrapper(@Nonnull ItemStack itemStack) {
        this.itemStack = itemStack;
        this.itemMeta = this.itemStack.hasItemMeta() ? this.itemStack.getItemMeta() : null;
    }

    public ItemWrapper(@Nonnull ItemStack itemStack, @Nullable ItemMeta itemMeta) {
        this.itemStack = itemStack;
        this.itemMeta = itemMeta;
    }

    @Nonnull
    public static ItemStack[] getItemArray(@Nonnull ItemWrapper[] itemWrappers) {
        ItemStack[] itemStacks = new ItemStack[itemWrappers.length];
        for (int i = 0, length = itemStacks.length; i < length; i++) {
            itemStacks[i] = itemWrappers[i].getItemStack();
        }
        return itemStacks;
    }

    @Nonnull
    public static ItemStack[] getItemArray(@Nonnull List<? extends ItemWrapper> itemWrapperList) {
        ItemStack[] itemStacks = new ItemStack[itemWrapperList.size()];
        for (int i = 0, length = itemStacks.length; i < length; i++) {
            itemStacks[i] = itemWrapperList.get(i).getItemStack();
        }
        return itemStacks;
    }

    @Nonnull
    public static ItemStack[] getCopiedItemArray(@Nonnull List<? extends ItemWrapper> itemWrapperList) {
        ItemStack[] itemStacks = new ItemStack[itemWrapperList.size()];
        for (int i = 0, length = itemStacks.length; i < length; i++) {
            itemStacks[i] = ItemStackUtil.cloneItem(itemWrapperList.get(i).getItemStack());
        }
        return itemStacks;
    }

    @Nonnull
    public static List<ItemStack> getItemList(@Nonnull ItemWrapper[] itemWrappers) {
        List<ItemStack> itemStackList = new ArrayList<>(itemWrappers.length);
        for (ItemWrapper itemWrapper : itemWrappers) {
            itemStackList.add(itemWrapper.getItemStack());
        }
        return itemStackList;
    }

    @Nonnull
    public static List<ItemStack> getItemList(@Nonnull List<? extends ItemWrapper> itemWrapperList) {
        List<ItemStack> itemStackList = new ArrayList<>(itemWrapperList.size());
        for (ItemWrapper itemWrapper : itemWrapperList) {
            itemStackList.add(itemWrapper.getItemStack());
        }
        return itemStackList;
    }

    @Nonnull
    public ItemStack getItemStack() {
        // Once the stack escapes, callers may edit it before reading its original metadata.
        if (this.pendingMeta == this.itemStack) {
            separateRecipeMeta();
        }
        return this.itemStack;
    }

    public void setItemStack(@Nonnull ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    @Nullable
    public ItemMeta getItemMeta() {
        if (this.pendingMeta != null) {
            resolveRecipeMeta();
        }
        return this.itemMeta;
    }

    public void setItemMeta(@Nullable ItemMeta itemMeta) {
        this.itemMeta = itemMeta;
        this.pendingMeta = null;
    }

    public boolean hasItemMeta() {
        return getItemMeta() != null;
    }

    public void updateItemMeta() {
        this.itemMeta = this.itemStack.hasItemMeta() ? this.itemStack.getItemMeta() : null;
        this.pendingMeta = null;
    }

    public void newWrap(@Nonnull ItemStack itemStack) {
        this.itemStack = itemStack;
        this.itemMeta = this.itemStack.hasItemMeta() ? this.itemStack.getItemMeta() : null;
        this.pendingMeta = null;
    }

    public void newWrap(@Nonnull ItemStack itemStack, @Nullable ItemMeta itemMeta) {
        this.itemStack = itemStack;
        this.itemMeta = itemMeta;
        this.pendingMeta = null;
    }

    @Nonnull
    public ItemWrapper shallowClone() {
        return new ItemWrapper(this.itemStack, getItemMeta());
    }

    @Nonnull
    public ItemWrapper deepClone() {
        return new ItemWrapper(new ItemStack(this.itemStack));
    }

    @Override
    public int hashCode() {
        int hash = 31 + this.itemStack.getType().hashCode();
        hash = hash * 31 + this.itemStack.getAmount();
        hash = hash * 31 + getDamageValue();
        ItemMeta meta = getItemMeta();
        hash = hash * 31 + (meta != null ? meta.hashCode() : 0);
        return hash;
    }

    protected int getDamageValue() {
        ItemMeta stackMeta = this.itemStack.hasItemMeta() ? this.itemStack.getItemMeta() : null;
        return stackMeta instanceof Damageable damageable ? damageable.getDamage() : 0;
    }

    @Override
    public boolean equals(@Nonnull Object obj) {
        if (this.itemStack instanceof ItemStackWrapper) {
            return new ItemStack(this.itemStack).equals(obj);
        } else {
            return this.itemStack.equals(obj);
        }
    }
}
