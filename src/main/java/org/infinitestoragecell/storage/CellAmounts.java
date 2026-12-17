package org.infinitestoragecell.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.function.Function;
import java.util.function.ObjLongConsumer;
import java.util.function.ToIntFunction;

interface CellAmounts<K> {
    boolean isEmpty();
    double bytes();
    void collect(ObjLongConsumer<K> out);
    long insert(K key, long request, boolean mutate);
    long extract(K key, long request, boolean mutate);
    CompoundTag save(Function<K, CompoundTag> encode);
    BigCellAmounts<K> upgrade();

    static <K> CellAmounts<K> load(CompoundTag nbt, Function<CompoundTag, K> decode, ToIntFunction<K> perByte) {
        var keys = nbt.getList("keys", Tag.TAG_COMPOUND);
        if (nbt.contains("bigAmounts", Tag.TAG_LIST)) {
            return BigCellAmounts.load(keys, nbt.getList("bigAmounts", Tag.TAG_BYTE_ARRAY), decode, perByte);
        }
        long[] values = nbt.getLongArray("amounts");
        int size = Math.min(keys.size(), values.length);
        var result = new LongCellAmounts<K>(size, perByte);
        for (int i = 0; i < size; i++) {
            K key = decode.apply(keys.getCompound(i));
            if (key != null && values[i] > 0) result.insert(key, values[i], true);
        }
        return result;
    }
}
