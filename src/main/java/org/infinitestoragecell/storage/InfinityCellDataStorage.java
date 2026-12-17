package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

abstract sealed class InfinityCellDataStorage permits LongCellStorage, BigCellStorage {
    static MapCodec<InfinityCellDataStorage> codec() {
        // Preserve the 1.3 data field. The selected field identifies the backing store.
        return Codec.mapEither(LongCellStorage.codecForLong().fieldOf("data"), BigCellStorage.codecForBig().fieldOf("big"))
                .xmap(either -> either.map(normal -> normal, big -> big),
                        data -> data instanceof LongCellStorage normal ? Either.left(normal) : Either.right((BigCellStorage) data));
    }

    double bytes;

    abstract boolean isEmpty();
    abstract long insert(AEKey key, long amount, boolean apply);
    abstract long extract(AEKey key, long amount, boolean apply);
    abstract void collect(KeyCounter out);

    final double bytes() {
        return Math.min(Double.MAX_VALUE, Math.max(0, bytes));
    }

    static void report(KeyCounter out, AEKey key, long amount) {
        long current = out.get(key);
        out.set(key, current > Long.MAX_VALUE - amount ? Long.MAX_VALUE : current + amount);
    }
}
