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
}
