package org.infinitestoragecell.storage;

import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.math.BigInteger;
import java.util.function.Function;
import java.util.function.ObjDoubleConsumer;
import java.util.function.ObjLongConsumer;

final class LongCellAmounts<K> implements CellAmounts<K> {
    private final Object2LongOpenHashMap<K> counts;

    LongCellAmounts(int size) {
        counts = new Object2LongOpenHashMap<>(size);
    }

    void loadEntry(K key, long count) { counts.put(key, count); }
    @Override public boolean isEmpty() { return counts.isEmpty(); }

    @Override
    public BigCellAmounts<K> upgrade() {
        var result = new BigCellAmounts<K>(counts.size());
        forEachVisible((key, amount) -> result.loadEntry(key, BigInteger.valueOf(amount)));
        return result;
    }

    @Override
    public long insert(K key, long amount, boolean commit) {
        if (amount <= 0) return 0;
        if (!commit) return Math.min(amount, Long.MAX_VALUE - counts.getLong(key));
        long[] accepted = {amount};
        counts.computeLong(key, (ignored, current) -> {
            if (current == null) return amount;
            accepted[0] = Math.min(amount, Long.MAX_VALUE - current);
            return current + accepted[0];
        });
        return accepted[0];
    }

    @Override
    public long extract(K key, long amount, boolean commit) {
        if (amount <= 0) return 0;
        if (!commit) return Math.min(amount, counts.getLong(key));
        long[] taken = {0};
        counts.computeLongIfPresent(key, (ignored, current) -> {
            taken[0] = Math.min(amount, current);
            return taken[0] == current ? null : current - taken[0];
        });
        return taken[0];
    }

    @Override
    public void forEachVisible(ObjLongConsumer<K> consumer) {
        for (var entry : Object2LongMaps.fastIterable(counts)) {
            consumer.accept(entry.getKey(), entry.getLongValue());
        }
    }

    @Override
    public void forEachAmount(ObjDoubleConsumer<K> consumer) {
        forEachVisible((key, count) -> consumer.accept(key, count));
    }

    @Override
    public CompoundTag save(Function<K, CompoundTag> encode) {
        var tag = new CompoundTag();
        var keys = new ListTag();
        long[] values = new long[counts.size()];
        int i = 0;
        for (var entry : Object2LongMaps.fastIterable(counts)) {
            keys.add(encode.apply(entry.getKey()));
            values[i++] = entry.getLongValue();
        }
        tag.put("keys", keys);
        tag.putLongArray("amounts", values);
        return tag;
    }
}
