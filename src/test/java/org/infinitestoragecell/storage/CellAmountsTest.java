package org.infinitestoragecell.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.util.HashMap;

import static org.junit.Assert.*;

public class CellAmountsTest {
    private static final long MAX = Long.MAX_VALUE;

    private static CompoundTag encode(String name) {
        var tag = new CompoundTag();
        tag.putString("name", name);
        return tag;
    }

    private static CellAmounts<String> reload(CompoundTag tag) throws IOException {
        var bytes = new ByteArrayOutputStream();
        NbtIo.writeCompressed(tag, bytes);
        var restored = NbtIo.readCompressed(new ByteArrayInputStream(bytes.toByteArray()));
        return CellAmounts.load(restored, key -> key.getString("name"));
    }

    @Test public void normalCellCapsAndSimulates() {
        var amounts = new LongCellAmounts<String>(0);
        assertEquals(MAX - 3, amounts.insert("a", MAX - 3, true));
        assertEquals(3, amounts.insert("a", 10, false));
        assertEquals(3, amounts.insert("a", 10, true));
        assertEquals(0, amounts.insert("a", 1, true));
        assertEquals(MAX, amounts.extract("a", MAX, false));
        assertEquals(MAX, amounts.extract("a", MAX, true));
        assertTrue(amounts.isEmpty());
    }

    @Test public void legacySaveUpgradesOnceAndStaysBig() throws IOException {
        var amounts = new LongCellAmounts<String>(0);
        amounts.insert("a", MAX, true);
        var tag = amounts.save(CellAmountsTest::encode);
        assertFalse(tag.contains("bigAmounts"));
        var upgraded = reload(tag).upgrade();
        assertSame(upgraded, upgraded.upgrade());
        assertEquals(1, upgraded.insert("a", 1, false));
        assertEquals(1, upgraded.insert("a", 1, true));
        assertEquals(MAX, upgraded.extract("a", MAX, true));
        var small = upgraded.save(CellAmountsTest::encode);
        assertFalse(small.contains("amounts"));
        assertTrue(small.contains("bigAmounts", Tag.TAG_LIST));
        var loaded = reload(small);
        assertSame(loaded, loaded.upgrade());
        assertEquals(1, loaded.extract("a", MAX, true));
    }

    @Test public void readsOldOverflowFormat() throws IOException {
        var amounts = new LongCellAmounts<String>(0);
        amounts.insert("a", MAX, true);
        var tag = amounts.save(CellAmountsTest::encode);
        var overflow = new CompoundTag();
        overflow.putByteArray("0", BigInteger.ONE.shiftLeft(63).toByteArray());
        tag.put("bigAmounts", overflow);
        var loaded = reload(tag);
        assertEquals(MAX, loaded.extract("a", MAX, true));
        assertEquals(1, loaded.extract("a", MAX, true));
    }

    @Test public void multipleLargeKeysRoundTripAndDrainPrecisely() throws IOException {
        var amounts = new BigCellAmounts<String>(0);
        for (int i = 0; i < 1000; i++) amounts.insert("item", MAX, true);
        amounts.insert("fluid", MAX, true);
        amounts.insert("fluid", 19, true);
        amounts.insert("small", 7, true);
        var restored = reload(amounts.save(CellAmountsTest::encode));
        var visible = new HashMap<String, Long>();
        restored.forEachVisible(visible::put);
        assertEquals(Long.valueOf(MAX), visible.get("fluid"));
        assertEquals(Long.valueOf(MAX), visible.get("item"));
        assertEquals(Long.valueOf(7), visible.get("small"));
        assertEquals(MAX, restored.extract("fluid", MAX, false));
        assertEquals(MAX, restored.extract("fluid", MAX, true));
        assertEquals(19, restored.extract("fluid", MAX, true));
        for (int i = 0; i < 1000; i++) assertEquals(MAX, restored.extract("item", MAX, true));
        assertEquals(7, restored.extract("small", MAX, true));
        assertTrue(restored.isEmpty());
    }

    @Test public void oneHashPerExistingKeyUpdate() {
        class Key {
            int calls;
            @Override public int hashCode() { calls++; return 123; }
        }
        var key = new Key();
        for (CellAmounts<Key> counts : java.util.List.of(new LongCellAmounts<Key>(16), new BigCellAmounts<Key>(16))) {
            counts.insert(key, 3, true);
            key.calls = 0;
            counts.insert(key, 1, true);
            assertEquals(1, key.calls);
            key.calls = 0;
            counts.extract(key, 1, true);
            assertEquals(1, key.calls);
        }
    }
}
