package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

public abstract class InfinityCellDataStorage {
    // Retain original tags for keys whose add-on is temporarily absent.
    protected record Unresolved(CompoundTag key, Number amount) {}
    protected final List<Unresolved> unresolved = new ArrayList<>();
    private CompoundTag snapshot;
    private double bytes;
    private double correction;

    abstract boolean isEmpty();
    abstract long insert(AEKey key, long request, boolean commit);
    abstract long extract(AEKey key, long request, boolean commit);
    abstract void collect(KeyCounter out);
    abstract CompoundTag encode();

    double bytes() {
        return bytes + correction;
    }

    protected void changed(AEKey key, double delta) {
        snapshot = null;
        if (isEmpty()) {
            bytes = correction = 0;
            return;
        }
        // Compensate for small changes alongside very large stacks in the tooltip.
        delta /= key.getAmountPerByte();
        double sum = bytes + delta;
        correction += Math.abs(bytes) >= Math.abs(delta) ? (bytes - sum) + delta : (delta - sum) + bytes;
        bytes = sum;
    }

    protected static void report(KeyCounter out, AEKey key, long count) {
        long other = out.get(key);
        out.set(key, other > Long.MAX_VALUE - count ? Long.MAX_VALUE : other + count);
    }

    public final CompoundTag toNbt() {
        if (snapshot == null) snapshot = encode();
        return snapshot;
    }

    public static InfinityCellDataStorage fromNbt(CompoundTag nbt) {
        InfinityCellDataStorage storage = nbt.contains("bigAmounts", Tag.TAG_LIST)
                ? BigCellDataStorage.decode(nbt) : LongCellDataStorage.decode(nbt);
        storage.snapshot = nbt;
        return storage;
    }
}
