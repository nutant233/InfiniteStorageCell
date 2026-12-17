package org.infinitestoragecell.storage;

import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.function.Function;
import java.util.function.ObjDoubleConsumer;
import java.util.function.ObjLongConsumer;

final class BigCellAmounts<K> implements CellAmounts<K> {
    private final HashMap<K, BigInteger> counts;

    BigCellAmounts(int size) {
        counts = new HashMap<>((int) Math.ceil(size / 0.75));
    }

    void loadEntry(K key, BigInteger value) {
        if (value.signum() > 0) counts.put(key, value);
    }

    private static long visible(BigInteger value) {
        return value.bitLength() > 63 ? Long.MAX_VALUE : value.longValue();
    }

    @Override public boolean isEmpty() { return counts.isEmpty(); }
    @Override public BigCellAmounts<K> upgrade() { return this; }

    @Override
    public long insert(K key, long amount, boolean commit) {
        if (amount <= 0) return 0;
        if (commit) counts.merge(key, BigInteger.valueOf(amount), BigInteger::add);
        return amount;
    }

    @Override
    public long extract(K key, long amount, boolean commit) {
        if (amount <= 0) return 0;
        if (!commit) return Math.min(amount, visible(counts.getOrDefault(key, BigInteger.ZERO)));
        // computeIfPresent handles both replacement and deletion with one lookup.
        long[] taken = {0};
        counts.computeIfPresent(key, (ignored, current) -> {
            taken[0] = Math.min(amount, visible(current));
            if (current.bitLength() <= 63 && taken[0] == current.longValue()) return null;
            return current.subtract(BigInteger.valueOf(taken[0]));
        });
        return taken[0];
    }

    @Override
    public void forEachVisible(ObjLongConsumer<K> consumer) {
        counts.forEach((key, value) -> consumer.accept(key, visible(value)));
    }

    @Override
    public void forEachAmount(ObjDoubleConsumer<K> consumer) {
        counts.forEach((key, value) -> consumer.accept(key, value.doubleValue()));
    }

    @Override
    public CompoundTag save(Function<K, CompoundTag> encode) {
        var tag = new CompoundTag();
        var keys = new ListTag();
        var values = new ListTag();
        counts.forEach((key, value) -> {
            keys.add(encode.apply(key));
            values.add(new ByteArrayTag(value.toByteArray()));
        });
        tag.put("keys", keys);
        tag.put("bigAmounts", values);
        return tag;
    }
}
