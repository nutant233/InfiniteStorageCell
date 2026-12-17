package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

final class LongCellStorage extends InfinityCellDataStorage {
    private final Object2LongOpenHashMap<AEKey> amounts;

    LongCellStorage(int size) {
        amounts = new Object2LongOpenHashMap<>(size);
    }

    BigCellStorage upgrade() {
        var big = new BigCellStorage(amounts.size());
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            big.insert(entry.getKey(), entry.getLongValue(), true);
        }
        return big;
    }

    @Override
    boolean isEmpty() {
        return amounts.isEmpty();
    }

    @Override
    long insert(AEKey key, long amount, boolean commit) {
        long current = amounts.getLong(key);
        long accepted = Math.min(amount, Long.MAX_VALUE - current);
        if (commit && accepted > 0) {
            amounts.put(key, current + accepted);
            bytes += (double) accepted / key.getAmountPerByte();
        }
        return accepted;
    }

    @Override
    long extract(AEKey key, long amount, boolean commit) {
        long current = amounts.getLong(key);
        long taken = Math.min(current, amount);
        if (commit && taken > 0) {
            if (taken == current) amounts.removeLong(key);
            else amounts.put(key, current - taken);
            bytes = amounts.isEmpty() ? 0 : bytes - (double) taken / key.getAmountPerByte();
        }
        return taken;
    }

    @Override
    void collect(KeyCounter out) {
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            out.add(entry.getKey(), entry.getLongValue());
        }
    }

    @Override
    ListTag toNbt(HolderLookup.Provider provider) {
        var nbt = new ListTag();
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            nbt.add(GenericStack.writeTag(provider, new GenericStack(entry.getKey(), entry.getLongValue())));
        }
        return nbt;
    }

    @Override
    void load(GenericStack stack, CompoundTag tag) {
        amounts.put(stack.what(), stack.amount());
        bytes += (double) stack.amount() / stack.what().getAmountPerByte();
    }
}
