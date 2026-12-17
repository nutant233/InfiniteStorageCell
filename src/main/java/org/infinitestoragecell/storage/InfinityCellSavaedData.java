package org.infinitestoragecell.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class InfinityCellSavaedData extends SavedData {

    public static InfinityCellSavaedData INSTANCE = new InfinityCellSavaedData();

    private final Map<UUID, InfinityCellDataStorage> cells = new HashMap<>();

    public InfinityCellSavaedData() {
    }

    public InfinityCellSavaedData(CompoundTag nbt, HolderLookup.Provider provider) {
        ListTag cellList = nbt.getList("list", CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < cellList.size(); i++) {
            CompoundTag cell = cellList.getCompound(i);
            cells.put(cell.getUUID("uuid"), InfinityCellDataStorage.fromNbt(provider, cell.getList("data", Tag.TAG_COMPOUND), cell.getBoolean("big")));
        }
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag nbt, HolderLookup.@NotNull Provider provider) {
        ListTag cellList = new ListTag();
        for (Map.Entry<UUID, InfinityCellDataStorage> entry : cells.entrySet()) {
            CompoundTag cell = new CompoundTag();
            cell.putUUID("uuid", entry.getKey());
            if (entry.getValue() instanceof BigCellStorage) cell.putBoolean("big", true);
            cell.put("data", entry.getValue().toNbt(provider));
            cellList.add(cell);
        }
        nbt.put("list", cellList);
        return nbt;
    }

    public InfinityCellDataStorage getCell(UUID uuid) {
        return cells.get(uuid);
    }

    public void modifyCell(UUID uuid, InfinityCellDataStorage storage) {
        cells.put(uuid, storage);
        setDirty();
    }

    public void removeCell(UUID uuid) {
        cells.remove(uuid);
        setDirty();
    }
}
