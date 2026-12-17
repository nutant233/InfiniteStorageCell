package org.infinitestoragecell.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.math.BigInteger;
import java.util.function.Function;
import java.util.function.ObjDoubleConsumer;
import java.util.function.ObjLongConsumer;

interface CellAmounts<K> {
    boolean isEmpty();
    long insert(K key, long amount, boolean commit);
    long extract(K key, long amount, boolean commit);
    void forEachVisible(ObjLongConsumer<K> consumer);
    void forEachAmount(ObjDoubleConsumer<K> consumer);
    CompoundTag save(Function<K, CompoundTag> encode);
    BigCellAmounts<K> upgrade();

    static <K> CellAmounts<K> load(CompoundTag tag, Function<CompoundTag, K> decode) {
        var keys = tag.getList("keys", Tag.TAG_COMPOUND);
        if (tag.contains("bigAmounts", Tag.TAG_LIST)) {
            var counts = tag.getList("bigAmounts", Tag.TAG_BYTE_ARRAY);
            var result = new BigCellAmounts<K>(keys.size());
            for (int i = 0; i < Math.min(keys.size(), counts.size()); i++) {
                K key = decode.apply(keys.getCompound(i));
                byte[] bytes = ((net.minecraft.nbt.ByteArrayTag) counts.get(i)).getAsByteArray();
                if (key != null && bytes.length > 0) result.loadEntry(key, new BigInteger(bytes));
            }
            return result;
        }
        long[] counts = tag.getLongArray("amounts");
        // Earlier BigInteger builds saved overflow entries in a compound indexed by key position.
        if (tag.contains("bigAmounts", Tag.TAG_COMPOUND)) {
            var old = tag.getCompound("bigAmounts");
            var result = new BigCellAmounts<K>(keys.size());
            for (int i = 0; i < Math.min(keys.size(), counts.length); i++) {
                K key = decode.apply(keys.getCompound(i));
                byte[] bytes = old.getByteArray(Integer.toString(i));
                if (key != null) result.loadEntry(key, bytes.length == 0 ? BigInteger.valueOf(counts[i]) : new BigInteger(bytes));
            }
            return result;
        }
        var result = new LongCellAmounts<K>(keys.size());
        for (int i = 0; i < Math.min(keys.size(), counts.length); i++) {
            K key = decode.apply(keys.getCompound(i));
            if (key != null && counts[i] > 0) result.loadEntry(key, counts[i]);
        }
        return result;
    }
}
