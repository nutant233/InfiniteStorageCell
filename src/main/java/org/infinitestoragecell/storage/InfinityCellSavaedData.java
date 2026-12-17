package org.infinitestoragecell.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InfinityCellSavaedData extends SavedData {

    public static InfinityCellSavaedData INSTANCE = new InfinityCellSavaedData();

    private final Map<UUID, InfinityCellDataStorage> cells = new HashMap<>();

    public InfinityCellSavaedData() {
    }

    public InfinityCellSavaedData(CompoundTag nbt) {
        ListTag cellList = nbt.getList("list", CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < cellList.size(); i++) {
            CompoundTag cell = cellList.getCompound(i);
            cells.put(cell.getUUID("uuid"), InfinityCellDataStorage.fromNbt(cell.getCompound("data")));
        }
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag nbt) {
        ListTag cellList = new ListTag();
        for (Map.Entry<UUID, InfinityCellDataStorage> entry : cells.entrySet()) {
            CompoundTag cell = new CompoundTag();
            cell.putUUID("uuid", entry.getKey());
            cell.put("data", entry.getValue().toNbt());
            cellList.add(cell);
        }
        nbt.put("list", cellList);
        return nbt;
    }

    // Older builds saved cells in whichever dimension loaded last. Keep those
    // records in their original SavedData, with overworld records taking priority.
    private final Map<UUID, InfinityCellSavaedData> legacyOwners = new HashMap<>();

    public void registerLegacyData(InfinityCellSavaedData data) {
        for (UUID id : data.cells.keySet()) {
            if (!cells.containsKey(id)) legacyOwners.putIfAbsent(id, data);
        }
    }

    public InfinityCellDataStorage getCell(UUID uuid) {
        return legacyOwners.getOrDefault(uuid, this).cells.get(uuid);
    }

    public void modifyCell(UUID uuid, InfinityCellDataStorage storage) {
        var owner = legacyOwners.getOrDefault(uuid, this);
        owner.cells.put(uuid, storage);
        owner.setDirty();
    }

    public void removeCell(UUID uuid) {
        var owner = legacyOwners.getOrDefault(uuid, this);
        legacyOwners.remove(uuid);
        owner.cells.remove(uuid);
        owner.setDirty();
    }
}
