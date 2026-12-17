package org.infinitestoragecell.storage;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.infinitestoragecell.Config;
import org.infinitestoragecell.InfinityCellItem;

import java.util.UUID;

public final class InfinityCellInventory implements StorageCell {
    private final ItemStack stack;
    private final ISaveProvider container;
    private final InfinityCellItem item;
    private final boolean unlimited;
    private UUID id;
    private boolean pending;

    private InfinityCellInventory(InfinityCellItem item, ItemStack stack, ISaveProvider container) {
        this.item = item;
        unlimited = item.isBig();
        this.stack = stack;
        this.container = container;
        var tag = stack.getTag();
        if (tag != null && tag.hasUUID("uuid")) id = tag.getUUID("uuid");
    }

    static InfinityCellInventory createInventory(ItemStack stack, ISaveProvider container) {
        return stack.getItem() instanceof InfinityCellItem item ? new InfinityCellInventory(item, stack, container) : null;
    }

    @Override
    public CellState getStatus() {
        return id == null ? CellState.EMPTY : CellState.NOT_EMPTY;
    }

    @Override
    public double getIdleDrain() {
        return Config.idleDrain;
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        var data = InfinityCellSavaedData.INSTANCE;
        if (id == null || data == null) return;
        var cell = data.get(id);
        if (cell != null) cell.collect(out);
    }

    private void changed(InfinityCellSavaedData data, InfinityCellDataStorage cell) {
        data.setDirty();
        if (cell.isEmpty()) {
            data.removeCell(id);
            id = null;
            stack.removeTagKey("uuid");
            stack.removeTagKey("bytes");
        }
        pending = true;
        if (container != null) container.saveChanges();
        else persist();
    }

    @Override
    public void persist() {
        if (!pending) return;
        var data = InfinityCellSavaedData.INSTANCE;
        if (id != null && data != null) {
            var cell = data.get(id);
            if (cell != null) stack.getOrCreateTag().putDouble("bytes", cell.bytes());
        }
        pending = false;
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount <= 0 || !item.accepts(what)) return 0;
        if (what instanceof AEItemKey key && key.getItem() instanceof InfinityCellItem) return 0;
        var data = InfinityCellSavaedData.INSTANCE;
        if (data == null) return 0;
        var cell = id == null ? null : data.get(id);
        if (id != null && cell == null) return 0;
        boolean commit = mode == Actionable.MODULATE;
        if (cell == null) {
            if (!commit) return amount;
            id = UUID.randomUUID();
            stack.getOrCreateTag().putUUID("uuid", id);
            cell = data.create(id, unlimited);
        }
        long accepted = cell.insert(what, amount, unlimited, commit);
        if (commit && accepted > 0) changed(data, cell);
        return accepted;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        var data = InfinityCellSavaedData.INSTANCE;
        if (amount <= 0 || id == null || data == null || !item.accepts(what)) return 0;
        var cell = data.get(id);
        if (cell == null) return 0;
        boolean commit = mode == Actionable.MODULATE;
        long extracted = cell.extract(what, amount, unlimited, commit);
        if (commit && extracted > 0) changed(data, cell);
        return extracted;
    }
}
