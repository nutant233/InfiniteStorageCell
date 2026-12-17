package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.UUID;

public class BigCellStorageTest {
    public static void main(String[] args) throws Exception {
        checkLegacyChemical();
        var item = new AEKey(1);
        var other = new AEKey(2);
        var ordinary = new LongCellDataStorage();
        long max = Long.MAX_VALUE;
        assert ordinary.insert(item, max, true) == max;
        assert ordinary.insert(item, 1, true) == 0;
        var legacy = ordinary.toNbt();
        assert !legacy.contains("bigAmounts");
        var big = ((LongCellDataStorage) InfinityCellDataStorage.fromNbt(legacy)).upgrade();
        big.insert(other, 1, true);
        var before = big.toNbt();
        assert !before.contains("amounts");
        assert big.insert(item, max, false) == max;
        assert big.extract(item, 3, false) == 3;
        assert big.toNbt() == before;
        assert big.insert(item, max, true) == max;
        assert big.insert(item, 51, true) == 51;

        var data = new InfinityCellSavaedData();
        UUID id = UUID.randomUUID();
        data.modifyCell(id, big);
        var buffer = new ByteArrayOutputStream();
        NbtIo.writeCompressed(data.save(new CompoundTag()), buffer);
        var saved = NbtIo.readCompressed(new ByteArrayInputStream(buffer.toByteArray()));
        var result = new InfinityCellSavaedData(saved).getCell(id);
        assert result instanceof BigCellDataStorage;
        var out = new KeyCounter();
        out.set(item, 99);
        result.collect(out);
        assert out.get(item) == max;
        assert result.extract(item, max, true) == max;
        assert result.extract(item, max, true) == max;
        assert result.extract(item, max, true) == 51;
        assert result.extract(other, 1, true) == 1;
        assert result.isEmpty();
        System.out.println("BigInteger storage tests passed");
    }

    private static void checkLegacyChemical() throws Exception {
        var chemical = new AEKey(17);
        var tag = chemical.toTagGeneric();
        tag.putString("#c", "appmek:chemical");
        var keys = new net.minecraft.nbt.ListTag();
        keys.add(tag);
        var legacy = new CompoundTag();
        legacy.put("keys", keys);
        legacy.putLongArray("amounts", new long[]{9876543210L});
        var cell = InfinityCellDataStorage.fromNbt(legacy);
        assert !cell.isEmpty();
        assert cell.extract(chemical, Long.MAX_VALUE, false) == 0;
        // Force snapshot regeneration while the key provider is unavailable.
        var other = new AEKey(2);
        cell.insert(other, 1, true);
        cell.extract(other, 1, true);
        assert !cell.isEmpty();
        var id = UUID.randomUUID();
        var world = new InfinityCellSavaedData();
        world.modifyCell(id, cell);
        var buffer = new ByteArrayOutputStream();
        NbtIo.writeCompressed(world.save(new CompoundTag()), buffer);
        AEKey.chemicalAvailable = true;
        var saved = NbtIo.readCompressed(new ByteArrayInputStream(buffer.toByteArray()));
        var restored = new InfinityCellSavaedData(saved).getCell(id);
        assert restored.extract(chemical, Long.MAX_VALUE, true) == 9876543210L;
        assert restored.isEmpty();
        AEKey.chemicalAvailable = false;
        System.out.println("Legacy chemical storage test passed");
    }
}
