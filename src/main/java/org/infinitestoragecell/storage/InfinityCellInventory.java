package org.infinitestoragecell.storage;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.infinitestoragecell.Config;
import org.infinitestoragecell.InfinityCellItem;

import java.text.DecimalFormat;
import java.util.UUID;

public class InfinityCellInventory implements StorageCell {

    private final ItemStack stack;
    private final ISaveProvider container;
    private final AEKeyType keyType;
    private final boolean unlimited;
    private InfinityCellDataStorage storage;
    private boolean isPersisted = true;

    private InfinityCellInventory(InfinityCellItem cellType, ItemStack stack, ISaveProvider saveProvider) {
        this.stack = stack;
        container = saveProvider;
        this.keyType = cellType.getKeyType();
        this.unlimited = cellType.isUnlimited();
    }

    @Override
    public CellState getStatus() {
        if (storage().isEmpty()) {
            return CellState.EMPTY;
        }
        return CellState.NOT_EMPTY;
    }

    @Override
    public double getIdleDrain() {
        return Config.idleDrain;
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }

    public boolean hasUUID() {
        return stack.hasTag() && stack.getTag().hasUUID("uuid");
    }

    public UUID getUUID() {
        return hasUUID() ? stack.getTag().getUUID("uuid") : null;
    }

    static InfinityCellInventory createInventory(ItemStack stack, ISaveProvider saveProvider) {
        if (stack.getItem() instanceof InfinityCellItem cellType) {
            return new InfinityCellInventory(cellType, stack, saveProvider);
        }
        return null;
    }

    private static InfinityCellSavaedData getStorageInstance() {
        return InfinityCellSavaedData.INSTANCE;
    }

    private InfinityCellDataStorage storage() {
        if (storage == null) {
            UUID id = getUUID();
            if (id != null) storage = getStorageInstance().getCell(id);
            if (storage == null) storage = new InfinityCellDataStorage();
        }
        return storage;
    }

    private void saveChanges() {
        isPersisted = false;
        if (container != null) {
            container.saveChanges();
        } else {
            persist();
        }
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        storage().collect(out);
    }

    @Override
    public void persist() {
        if (isPersisted) return;
        UUID id = getUUID();
        if (id != null) {
            if (storage.isEmpty()) {
                getStorageInstance().removeCell(id);
                stack.removeTagKey("uuid");
                stack.removeTagKey("bytes");
                storage = null;
            } else {
                getStorageInstance().modifyCell(id, storage);
                stack.getOrCreateTag().putDouble("bytes", storage.bytes());
            }
        }
        isPersisted = true;
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount <= 0 || (keyType != null && !keyType.contains(what))) return 0;
        if (what instanceof AEItemKey itemKey && itemKey.getItem() instanceof InfinityCellItem) return 0;
        if (mode == Actionable.SIMULATE && (unlimited || !hasUUID())) return amount;
        long accepted = storage().insert(what, amount, unlimited, mode == Actionable.MODULATE);
        if (accepted > 0 && mode == Actionable.MODULATE) {
            if (!hasUUID()) stack.getOrCreateTag().putUUID("uuid", UUID.randomUUID());
            saveChanges();
        }
        return accepted;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount <= 0 || !hasUUID()) return 0;
        long extracted = storage().extract(what, amount, unlimited, mode == Actionable.MODULATE);
        if (extracted > 0 && mode == Actionable.MODULATE) {
            saveChanges();
        }
        return extracted;
    }

    private static final DecimalFormat DF = new DecimalFormat("#.##");

    public static String formatDouble(double number) {
        if (number < 1_000) {
            return DF.format(number);
        } else if (number < 1_000_000) {
            return DF.format(number / 1_000) + "K";
        } else if (number < 1_000_000_000) {
            return DF.format(number / 1_000_000) + "M";
        } else if (number < 1_000_000_000_000.0) {
            return DF.format(number / 1_000_000_000) + "G";
        } else if (number < 1_000_000_000_000_000.0) {
            return DF.format(number / 1_000_000_000_000.0) + "T";
        } else if (number < 1_000_000_000_000_000_000.0) {
            return DF.format(number / 1_000_000_000_000_000.0) + "P";
        } else if (number < 1_000_000_000_000_000_000_000.0) {
            return DF.format(number / 1_000_000_000_000_000_000.0) + "E";
        } else if (number < 1_000_000_000_000_000_000_000_000.0) {
            return DF.format(number / 1_000_000_000_000_000_000_000.0) + "Z";
        } else {
            return DF.format(number / 1_000_000_000_000_000_000_000_000.0) + "Y";
        }
    }
}
