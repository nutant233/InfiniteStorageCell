package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

final class BigCellDataStorage extends InfinityCellDataStorage {
    private final Map<AEKey, BigInteger> amounts = new HashMap<>();

    @Override
    boolean isEmpty() {
        return amounts.isEmpty() && unresolved.isEmpty();
    }

    @Override
    long insert(AEKey key, long request, boolean commit) {
        if (commit) {
            amounts.merge(key, BigInteger.valueOf(request), BigInteger::add);
            changed(key, request);
        }
        return request;
    }

    private static long visible(BigInteger count) {
        return count.bitLength() > 63 ? Long.MAX_VALUE : count.longValue();
    }

    @Override
    long extract(AEKey key, long request, boolean commit) {
        BigInteger current = amounts.get(key);
        if (current == null) return 0;
        long extracted = Math.min(request, visible(current));
        if (commit) {
            BigInteger remaining = current.subtract(BigInteger.valueOf(extracted));
            if (remaining.signum() == 0) amounts.remove(key);
            else amounts.put(key, remaining);
            changed(key, -extracted);
        }
        return extracted;
    }

    @Override
    void collect(KeyCounter out) {
        amounts.forEach((key, value) -> report(out, key, visible(value)));
    }

    @Override
    CompoundTag encode() {
        ListTag keys = new ListTag();
        ListTag counts = new ListTag();
        amounts.forEach((key, value) -> {
            keys.add(key.toTagGeneric());
            counts.add(new ByteArrayTag(value.toByteArray()));
        });
        for (var entry : unresolved) {
            keys.add(entry.key());
            BigInteger count = entry.amount() instanceof BigInteger value
                    ? value : BigInteger.valueOf(entry.amount().longValue());
            counts.add(new ByteArrayTag(count.toByteArray()));
        }
        CompoundTag nbt = new CompoundTag();
        nbt.put("keys", keys);
        nbt.put("bigAmounts", counts);
        return nbt;
    }

    static BigCellDataStorage decode(CompoundTag nbt) {
        var storage = new BigCellDataStorage();
        ListTag keys = nbt.getList("keys", Tag.TAG_COMPOUND);
        ListTag counts = nbt.getList("bigAmounts", Tag.TAG_BYTE_ARRAY);
        for (int i = 0; i < Math.min(keys.size(), counts.size()); i++) {
            byte[] bytes = ((ByteArrayTag) counts.get(i)).getAsByteArray();
            if (bytes.length == 0) continue;
            BigInteger value = new BigInteger(bytes);
            if (value.signum() <= 0) continue;
            var tag = keys.getCompound(i);
            var key = AEKey.fromTagGeneric(tag);
            if (key == null) {
                storage.unresolved.add(new Unresolved(tag, value));
            } else {
                storage.amounts.put(key, value);
                storage.changed(key, value.doubleValue());
            }
        }
        return storage;
    }
}
