package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import net.minecraft.nbt.CompoundTag;

public class InfinityCellDataStorage {
    private CellAmounts<AEKey> amounts;

    public InfinityCellDataStorage() {
        this(new LongCellAmounts<>(0, AEKey::getAmountPerByte));
    }

    private InfinityCellDataStorage(CellAmounts<AEKey> amounts) {
        this.amounts = amounts;
    }

    boolean isEmpty() { return amounts.isEmpty(); }
    double bytes() { return amounts.bytes(); }

    long insert(AEKey key, long amount, boolean unlimited, boolean mutate) {
        if (unlimited) {
            if (!mutate) return Math.max(0, amount);
            amounts = amounts.upgrade();
        }
        return amounts.insert(key, amount, mutate);
    }

    long extract(AEKey key, long amount, boolean unlimited, boolean mutate) {
        long taken = amounts.extract(key, amount, mutate);
        if (unlimited && mutate && taken > 0) amounts = amounts.upgrade();
        return taken;
    }

    void collect(KeyCounter out) {
        amounts.collect(out::add);
    }

    public CompoundTag toNbt() {
        return amounts.save(AEKey::toTagGeneric);
    }

    public static InfinityCellDataStorage fromNbt(CompoundTag nbt) {
        return new InfinityCellDataStorage(CellAmounts.load(nbt, AEKey::fromTagGeneric, AEKey::getAmountPerByte));
    }
}
