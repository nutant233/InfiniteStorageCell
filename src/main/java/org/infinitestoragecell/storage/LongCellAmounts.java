package org.infinitestoragecell.storage;

import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.function.Function;
import java.util.function.ObjLongConsumer;
import java.util.function.ToIntFunction;

final class LongCellAmounts<K> implements CellAmounts<K> {
    private final Object2LongOpenHashMap<K> values;
    private final ToIntFunction<K> perByte;
    private double bytes;

    LongCellAmounts(int size, ToIntFunction<K> perByte) {
        this.values = new Object2LongOpenHashMap<>(size);
        this.perByte = perByte;
    }

    public boolean isEmpty() { return values.isEmpty(); }
    public double bytes() { return bytes; }

    public long insert(K key, long request, boolean mutate) {
        if (request <= 0) return 0;
        if (!mutate) return Math.min(request, Long.MAX_VALUE - values.getLong(key));
        long[] accepted = new long[1];
        values.computeLong(key, (k, current) -> {
            long old = current == null ? 0 : current;
            accepted[0] = Math.min(request, Long.MAX_VALUE - old);
            return old + accepted[0];
        });
        bytes += (double) accepted[0] / perByte.applyAsInt(key);
        return accepted[0];
    }

    public long extract(K key, long request, boolean mutate) {
        if (request <= 0) return 0;
        if (!mutate) return Math.min(request, values.getLong(key));
        long[] taken = new long[1];
        values.computeLongIfPresent(key, (k, old) -> {
            taken[0] = Math.min(request, old);
            return old == taken[0] ? null : old - taken[0];
        });
        if (taken[0] > 0) bytes = isEmpty() ? 0 : bytes - (double) taken[0] / perByte.applyAsInt(key);
        return taken[0];
    }

    public void collect(ObjLongConsumer<K> out) {
        for (var entry : Object2LongMaps.fastIterable(values)) out.accept(entry.getKey(), entry.getLongValue());
    }

    public BigCellAmounts<K> upgrade() {
        var big = new BigCellAmounts<K>(values.size(), perByte);
        collect((key, amount) -> big.insert(key, amount, true));
        return big;
    }

    public CompoundTag save(Function<K, CompoundTag> encode) {
        var nbt = new CompoundTag();
        var keys = new ListTag();
        long[] amounts = new long[values.size()];
        int index = 0;
        for (var entry : Object2LongMaps.fastIterable(values)) {
            keys.add(encode.apply(entry.getKey()));
            amounts[index++] = entry.getLongValue();
        }
        nbt.put("keys", keys);
        nbt.putLongArray("amounts", amounts);
        return nbt;
    }
}
