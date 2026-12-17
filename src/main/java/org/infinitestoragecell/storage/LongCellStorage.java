package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;

import java.util.ArrayList;
import java.util.List;

final class LongCellStorage extends InfinityCellDataStorage {
    private final Object2LongOpenHashMap<AEKey> amounts;

    LongCellStorage() {
        this(List.of());
    }

    private LongCellStorage(List<GenericStack> stacks) {
        amounts = new Object2LongOpenHashMap<>(stacks.size());
        for (var stack : stacks) {
            if (stack != null && stack.amount() > 0) {
                long old = amounts.put(stack.what(), stack.amount());
                bytes += (double) (stack.amount() - old) / stack.what().getAmountPerByte();
            }
        }
    }

    static Codec<LongCellStorage> codecForLong() {
        return GenericStack.FAULT_TOLERANT_LIST_CODEC.xmap(LongCellStorage::new, LongCellStorage::toStacks);
    }

    private List<GenericStack> toStacks() {
        var list = new ArrayList<GenericStack>(amounts.size());
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            list.add(new GenericStack(entry.getKey(), entry.getLongValue()));
        }
        return list;
    }

    BigCellStorage upgrade() {
        return new BigCellStorage(amounts, bytes);
    }

    @Override
    boolean isEmpty() {
        return amounts.isEmpty();
    }

    @Override
    long insert(AEKey key, long amount, boolean apply) {
        long current = amounts.getLong(key);
        long accepted = Math.min(amount, Long.MAX_VALUE - current);
        if (apply && accepted > 0) {
            amounts.put(key, current + accepted);
            bytes += (double) accepted / key.getAmountPerByte();
        }
        return accepted;
    }

    @Override
    long extract(AEKey key, long amount, boolean apply) {
        long current = amounts.getLong(key);
        long taken = Math.min(current, amount);
        if (apply && taken > 0) {
            if (taken == current) amounts.removeLong(key);
            else amounts.put(key, current - taken);
            bytes = isEmpty() ? 0 : bytes - (double) taken / key.getAmountPerByte();
        }
        return taken;
    }

    @Override
    void collect(KeyCounter out) {
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            report(out, entry.getKey(), entry.getLongValue());
        }
    }
}
