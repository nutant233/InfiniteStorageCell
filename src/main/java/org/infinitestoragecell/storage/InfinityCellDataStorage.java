package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

abstract sealed class InfinityCellDataStorage permits LongCellStorage, BigCellStorage {
    double bytes;

    abstract boolean isEmpty();
    abstract long insert(AEKey key, long amount, boolean commit);
    abstract long extract(AEKey key, long amount, boolean commit);
    abstract void collect(KeyCounter out);
    abstract ListTag toNbt(HolderLookup.Provider provider);
    abstract void load(GenericStack stack, CompoundTag tag);

    static InfinityCellDataStorage fromNbt(HolderLookup.Provider provider, ListTag nbt, boolean big) {
        InfinityCellDataStorage storage = big ? new BigCellStorage(nbt.size()) : new LongCellStorage(nbt.size());
        for (Tag entry : nbt) {
            var tag = (CompoundTag) entry;
            var stack = GenericStack.readTag(provider, tag);
            if (stack != null && stack.amount() > 0) storage.load(stack, tag);
        }
        return storage;
    }
}
