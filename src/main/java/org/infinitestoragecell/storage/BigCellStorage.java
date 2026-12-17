package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

final class BigCellStorage extends InfinityCellDataStorage {
    private record Entry(AEKey key, BigInteger total) {
        static final Codec<BigInteger> TOTAL = Codec.BYTE_BUFFER.comapFlatMap(buffer -> {
            byte[] bytes = new byte[buffer.remaining()];
            buffer.duplicate().get(bytes);
            BigInteger value = new BigInteger(1, bytes);
            return value.signum() > 0 ? DataResult.success(value) : DataResult.error(() -> "Invalid cell amount");
        }, value -> ByteBuffer.wrap(value.toByteArray()));
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                AEKey.CODEC.fieldOf("key").forGetter(Entry::key), TOTAL.fieldOf("total").forGetter(Entry::total)
        ).apply(instance, Entry::new));
    }

    private final HashMap<AEKey, BigInteger> amounts;

    BigCellStorage() {
        amounts = new HashMap<>();
    }

    BigCellStorage(Object2LongMap<AEKey> source, double bytes) {
        amounts = HashMap.newHashMap(source.size());
        for (var entry : Object2LongMaps.fastIterable(source)) {
            amounts.put(entry.getKey(), BigInteger.valueOf(entry.getLongValue()));
        }
        this.bytes = bytes;
    }

    private BigCellStorage(List<Entry> entries) {
        amounts = HashMap.newHashMap(entries.size());
        for (var entry : entries) {
            amounts.put(entry.key(), entry.total());
            bytes += entry.total().doubleValue() / entry.key().getAmountPerByte();
        }
    }

    static Codec<BigCellStorage> codecForBig() {
        return Entry.CODEC.listOf().xmap(BigCellStorage::new, storage -> {
            var entries = new ArrayList<Entry>(storage.amounts.size());
            storage.amounts.forEach((key, total) -> entries.add(new Entry(key, total)));
            return entries;
        });
    }

    @Override
    boolean isEmpty() {
        return amounts.isEmpty();
    }

    @Override
    long insert(AEKey key, long amount, boolean apply) {
        if (apply) {
            amounts.merge(key, BigInteger.valueOf(amount), BigInteger::add);
            bytes += (double) amount / key.getAmountPerByte();
        }
        return amount;
    }

    private static long visible(BigInteger value) {
        return value.bitLength() > 63 ? Long.MAX_VALUE : value.longValue();
    }

    @Override
    long extract(AEKey key, long amount, boolean apply) {
        var current = amounts.get(key);
        if (current == null) return 0;
        long taken = Math.min(amount, visible(current));
        if (apply) {
            var remaining = current.subtract(BigInteger.valueOf(taken));
            if (remaining.signum() == 0) amounts.remove(key);
            else amounts.put(key, remaining);
            bytes = isEmpty() ? 0 : bytes - (double) taken / key.getAmountPerByte();
        }
        return taken;
    }

    @Override
    void collect(KeyCounter out) {
        amounts.forEach((key, total) -> report(out, key, visible(total)));
    }
}
