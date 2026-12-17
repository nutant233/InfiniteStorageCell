package org.infinitestoragecell.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.infinitestoragecell.InfiniteStorageCell;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class InfinityCellSavedData extends SavedData {
    private record Cell(UUID id, InfinityCellDataStorage data) {
        static final Codec<Cell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("uuid").forGetter(Cell::id),
                InfinityCellDataStorage.codec().forGetter(Cell::data)
        ).apply(instance, Cell::new));
    }

    public static final SavedDataType<InfinityCellSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(InfiniteStorageCell.MODID, "infinite_storage_cell_data"),
            InfinityCellSavedData::new, Cell.CODEC.listOf().fieldOf("list").codec()
                    .xmap(InfinityCellSavedData::new, InfinityCellSavedData::snapshot), null);
    public static InfinityCellSavedData INSTANCE = new InfinityCellSavedData();

    private final Map<UUID, InfinityCellDataStorage> cells = new HashMap<>();

    public InfinityCellSavedData() {
    }

    private InfinityCellSavedData(List<Cell> list) {
        for (var cell : list) cells.put(cell.id(), cell.data());
    }

    private List<Cell> snapshot() {
        return cells.entrySet().stream().map(entry -> new Cell(entry.getKey(), entry.getValue())).toList();
    }

    InfinityCellDataStorage getCell(UUID uuid) {
        return cells.get(uuid);
    }

    InfinityCellDataStorage upgrade(UUID id) {
        var storage = cells.computeIfPresent(id, (uuid, existing) ->
                existing instanceof LongCellStorage normal ? normal.upgrade() : existing);
        setDirty();
        return storage;
    }

    void modifyCell(UUID uuid, InfinityCellDataStorage storage) {
        cells.put(uuid, storage);
        setDirty();
    }

    void removeCell(UUID uuid) {
        cells.remove(uuid);
        setDirty();
    }
}
