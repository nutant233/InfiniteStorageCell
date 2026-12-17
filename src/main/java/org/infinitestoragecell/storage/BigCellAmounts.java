package org.infinitestoragecell.storage;

import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.function.Function;
import java.util.function.ObjLongConsumer;
import java.util.function.ToIntFunction;

final class BigCellAmounts<K> implements CellAmounts<K> {
    private final HashMap<K, BigInteger> values;
    private final ToIntFunction<K> perByte;
    private double bytes;

    BigCellAmounts(int size, ToIntFunction<K> perByte) {
        values = new HashMap<>(size);
        this.perByte = perByte;
    }

    public boolean isEmpty() { return values.isEmpty(); }
    public double bytes() { return bytes; }
    public BigCellAmounts<K> upgrade() { return this; }

    private static long visible(BigInteger value) {
        return value.bitLength() > 63 ? Long.MAX_VALUE : value.longValue();
    }

    public long insert(K key, long request, boolean mutate) {
        if (request <= 0) return 0;
        if (mutate) {
            values.merge(key, BigInteger.valueOf(request), BigInteger::add);
            bytes += (double) request / perByte.applyAsInt(key);
        }
        return request;
    }

    public long extract(K key, long request, boolean mutate) {
        if (request <= 0) return 0;
        if (!mutate) return Math.min(request, visible(values.getOrDefault(key, BigInteger.ZERO)));
        long[] taken = new long[1];
        values.computeIfPresent(key, (k, old) -> {
            taken[0] = Math.min(request, visible(old));
            BigInteger remaining = old.subtract(BigInteger.valueOf(taken[0]));
            return remaining.signum() == 0 ? null : remaining;
        });
        if (taken[0] > 0) {
            bytes -= (double) taken[0] / perByte.applyAsInt(key);
            if (values.isEmpty()) bytes = 0;
            else if (bytes <= 0) {
                // A very large withdrawal can hide a small remainder in the display estimate.
                bytes = 0;
                values.forEach((k, v) -> bytes += v.doubleValue() / perByte.applyAsInt(k));
            }
        }
        return taken[0];
    }

    public void collect(ObjLongConsumer<K> out) {
        values.forEach((key, value) -> out.accept(key, visible(value)));
    }

    public CompoundTag save(Function<K, CompoundTag> encode) {
        var nbt = new CompoundTag();
        var keys = new ListTag();
        var amounts = new ListTag();
        values.forEach((key, value) -> {
            keys.add(encode.apply(key));
            amounts.add(new ByteArrayTag(value.toByteArray()));
        });
        nbt.put("keys", keys);
        nbt.put("bigAmounts", amounts);
        return nbt;
    }

    static <K> BigCellAmounts<K> load(ListTag keys, ListTag amounts, Function<CompoundTag, K> decode, ToIntFunction<K> perByte) {
        int size = Math.min(keys.size(), amounts.size());
        var result = new BigCellAmounts<K>(size, perByte);
        for (int i = 0; i < size; i++) {
            K key = decode.apply(keys.getCompound(i));
            byte[] raw = ((ByteArrayTag) amounts.get(i)).getAsByteArray();
            if (key == null || raw.length == 0) continue;
            BigInteger value = new BigInteger(raw);
            if (value.signum() <= 0) continue;
            result.values.put(key, value);
            result.bytes += value.doubleValue() / perByte.applyAsInt(key);
        }
        return result;
    }
}
