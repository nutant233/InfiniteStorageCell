package org.infinitestoragecell.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

final class LongCellDataStorage extends InfinityCellDataStorage {
    private final Object2LongOpenHashMap<AEKey> amounts = new Object2LongOpenHashMap<>();

    @Override
    boolean isEmpty() {
        return amounts.isEmpty() && unresolved.isEmpty();
    }

    @Override
    long insert(AEKey key, long request, boolean commit) {
        long current = amounts.getLong(key);
        long accepted = Math.min(request, Long.MAX_VALUE - current);
        if (commit && accepted > 0) {
            amounts.put(key, current + accepted);
            changed(key, accepted);
        }
        return accepted;
    }

    @Override
    long extract(AEKey key, long request, boolean commit) {
        long current = amounts.getLong(key);
        long extracted = Math.min(request, current);
        if (commit && extracted > 0) {
            if (extracted == current) amounts.removeLong(key);
            else amounts.put(key, current - extracted);
            changed(key, -extracted);
        }
        return extracted;
    }

    @Override
    void collect(KeyCounter out) {
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            report(out, entry.getKey(), entry.getLongValue());
        }
    }

    BigCellDataStorage upgrade() {
        var upgraded = new BigCellDataStorage();
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            upgraded.insert(entry.getKey(), entry.getLongValue(), true);
        }
        upgraded.unresolved.addAll(unresolved);
        return upgraded;
    }

    @Override
    CompoundTag encode() {
        ListTag keys = new ListTag();
        long[] counts = new long[amounts.size() + unresolved.size()];
        int i = 0;
        for (var entry : Object2LongMaps.fastIterable(amounts)) {
            keys.add(entry.getKey().toTagGeneric());
            counts[i++] = entry.getLongValue();
        }
        for (var entry : unresolved) {
            keys.add(entry.key());
            counts[i++] = entry.amount().longValue();
        }
        CompoundTag nbt = new CompoundTag();
        nbt.put("keys", keys);
        nbt.putLongArray("amounts", counts);
        return nbt;
    }

    static LongCellDataStorage decode(CompoundTag nbt) {
        var storage = new LongCellDataStorage();
        ListTag keys = nbt.getList("keys", Tag.TAG_COMPOUND);
        long[] counts = nbt.getLongArray("amounts");
        for (int i = 0; i < Math.min(keys.size(), counts.length); i++) {
            if (counts[i] <= 0) continue;
            var tag = keys.getCompound(i);
            var key = AEKey.fromTagGeneric(tag);
            if (key != null) storage.insert(key, counts[i], true);
            else storage.unresolved.add(new Unresolved(tag, counts[i]));
        }
        return storage;
    }
}
