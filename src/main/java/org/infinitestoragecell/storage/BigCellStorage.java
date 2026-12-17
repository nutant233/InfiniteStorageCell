package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.math.BigInteger;
import java.util.HashMap;

final class BigCellStorage extends InfinityCellDataStorage {
    private static final String EXACT = "isc_exact_amount";
    // A mutable slot lets partial withdrawals update the value after a single lookup.
    private static final class Count {
        BigInteger value;

        Count(BigInteger value) {
            this.value = value;
        }

        long visible() {
            return value.bitLength() > 63 ? Long.MAX_VALUE : value.longValue();
        }
    }

    private final Object2ObjectOpenHashMap<AEKey, Count> amounts;

    BigCellStorage(int size) {
        amounts = new Object2ObjectOpenHashMap<>(size);
    }

    @Override
    boolean isEmpty() {
        return amounts.isEmpty();
    }

    @Override
    long insert(AEKey key, long amount, boolean commit) {
        if (commit) {
            var count = amounts.computeIfAbsent(key, ignored -> new Count(BigInteger.ZERO));
            count.value = count.value.add(BigInteger.valueOf(amount));
            bytes += (double) amount / key.getAmountPerByte();
        }
        return amount;
    }

    @Override
    long extract(AEKey key, long amount, boolean commit) {
        var count = amounts.get(key);
        if (count == null) return 0;
        long taken = Math.min(amount, count.visible());
        if (commit) {
            count.value = count.value.subtract(BigInteger.valueOf(taken));
            if (count.value.signum() == 0) amounts.remove(key);
            bytes = amounts.isEmpty() ? 0 : bytes - (double) taken / key.getAmountPerByte();
        }
        return taken;
    }

    @Override
    void collect(KeyCounter out) {
        amounts.forEach((key, count) -> {
            long room = Long.MAX_VALUE - Math.max(0L, out.get(key));
            if (room > 0) out.add(key, Math.min(room, count.visible()));
        });
    }

    @Override
    ListTag toNbt(HolderLookup.Provider provider) {
        var nbt = new ListTag();
        amounts.forEach((key, count) -> {
            var tag = GenericStack.writeTag(provider, new GenericStack(key, count.visible()));
            tag.putByteArray(EXACT, count.value.toByteArray());
            nbt.add(tag);
        });
        return nbt;
    }

    @Override
    void load(GenericStack stack, CompoundTag tag) {
        var raw = tag.getByteArray(EXACT);
        var value = raw.length == 0 ? BigInteger.valueOf(stack.amount()) : new BigInteger(raw);
        if (value.signum() <= 0) return;
        amounts.put(stack.what(), new Count(value));
        bytes += value.doubleValue() / stack.what().getAmountPerByte();
    }
}
