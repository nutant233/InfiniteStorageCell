package org.infinitestoragecell.storage;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.infinitestoragecell.InfiniteStorageCell;
import org.infinitestoragecell.InfinityCellItem;

import java.util.UUID;

public class InfinityCellInventory implements StorageCell {

    private final ItemStack stack;
    private final ISaveProvider container;
    private final AEKeyType keyType;
    private final boolean big;
    private InfinityCellDataStorage storage;
    private boolean isPersisted = true;

    private InfinityCellInventory(AEKeyType keyType, ItemStack stack, ISaveProvider saveProvider) {
        this.stack = stack;
        big = stack.is(InfiniteStorageCell.INFINITY_BIG_CELL.get());
        container = saveProvider;
        this.keyType = keyType;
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
        return 512;
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }

    public boolean hasUUID() {
        return stack.get(InfiniteStorageCell.UUID) != null;
    }

    public UUID getUUID() {
        return stack.get(InfiniteStorageCell.UUID);
    }

    static InfinityCellInventory createInventory(ItemStack stack, ISaveProvider saveProvider) {
        if (stack.getItem() instanceof InfinityCellItem cellType) {
            return new InfinityCellInventory(cellType.getKeyType(), stack, saveProvider);
        }
        return null;
    }

    private static InfinityCellSavedData getStorageInstance() {
        return InfinityCellSavedData.INSTANCE;
    }

    private InfinityCellDataStorage storage() {
        if (storage != null) return storage;
        UUID id = getUUID();
        var found = id == null ? null : getStorageInstance().getCell(id);
        // A second wrapper can upgrade this UUID. Never cache the old long table on a Big cell.
        if (big && found instanceof LongCellStorage) return found;
        storage = found != null ? found : (big ? new BigCellStorage() : new LongCellStorage());
        return storage;
    }

    private InfinityCellDataStorage writableStorage() {
        var current = storage();
        if (big && current instanceof LongCellStorage) storage = getStorageInstance().upgrade(getUUID());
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
                stack.remove(InfiniteStorageCell.UUID);
                stack.remove(InfiniteStorageCell.BYTE);
                storage = null;
            } else {
                getStorageInstance().modifyCell(id, storage);
                stack.set(InfiniteStorageCell.BYTE, storage.bytes());
            }
        }
        isPersisted = true;
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount <= 0 || (keyType != null && !keyType.contains(what))) return 0;
        boolean apply = mode == Actionable.MODULATE;
        if (!apply && (big || !hasUUID())) return amount;
        var data = apply ? writableStorage() : storage();
        long accepted = data.insert(what, amount, apply);
        if (apply && accepted > 0) {
            if (!hasUUID()) stack.set(InfiniteStorageCell.UUID, UUID.randomUUID());
            saveChanges();
        }
        return accepted;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount <= 0 || !hasUUID()) return 0;
        boolean apply = mode == Actionable.MODULATE;
        var data = apply ? writableStorage() : storage();
        long extracted = data.extract(what, amount, apply);
        if (apply && extracted > 0) saveChanges();
        return extracted;
    }
}
