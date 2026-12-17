package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import net.minecraft.nbt.CompoundTag;

final class InfinityCellDataStorage {
    private CellAmounts<AEKey> amounts;
    private double bytes;
    private CompoundTag snapshot;

    InfinityCellDataStorage(boolean big) {
        amounts = big ? new BigCellAmounts<>(0) : new LongCellAmounts<>(0);
    }
    private InfinityCellDataStorage(CompoundTag nbt) {
        amounts = CellAmounts.load(nbt, AEKey::fromTagGeneric);
        recalculateBytes();
        snapshot = nbt;
    }

    boolean isEmpty() { return amounts.isEmpty(); }
    double bytes() { return bytes; }

    private void recalculateBytes() {
        bytes = 0;
        amounts.forEachAmount((key, count) -> bytes += count / key.getAmountPerByte());
    }

    long insert(AEKey key, long amount, boolean big, boolean commit) {
        if (amount <= 0) return 0;
        if (big && !commit) return amount;
        if (big) amounts = amounts.upgrade();
        long accepted = amounts.insert(key, amount, commit);
        if (commit && accepted > 0) {
            bytes += (double) accepted / key.getAmountPerByte();
            snapshot = null;
        }
        return accepted;
    }

    long extract(AEKey key, long amount, boolean big, boolean commit) {
        long taken = amounts.extract(key, amount, commit);
        if (commit && taken > 0) {
            if (big && !amounts.isEmpty()) amounts = amounts.upgrade();
            double removed = (double) taken / key.getAmountPerByte();
            bytes -= removed;
            if (isEmpty()) bytes = 0;
            else if (bytes <= Math.ulp(removed) * 2) recalculateBytes();
            snapshot = null;
        }
        return taken;
    }
    void collect(KeyCounter out) {
        amounts.forEachVisible((key, count) -> {
            long previous = out.get(key);
            out.set(key, previous > Long.MAX_VALUE - count ? Long.MAX_VALUE : previous + count);
        });
    }

    CompoundTag toNbt() {
        if (snapshot == null) snapshot = amounts.save(AEKey::toTagGeneric);
        return snapshot;
    }

    static InfinityCellDataStorage fromNbt(CompoundTag nbt) { return new InfinityCellDataStorage(nbt); }
}
