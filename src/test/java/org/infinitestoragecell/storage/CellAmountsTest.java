package org.infinitestoragecell.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import java.util.HashMap;

import static org.junit.Assert.*;

public class CellAmountsTest {
    private static final long MAX = Long.MAX_VALUE;
    private final CellAmounts<String> cell = new LongCellAmounts<>(0, key -> 8);

    private static CompoundTag encode(String key) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", key);
        return tag;
    }

    @Test
    public void normalCellCapsRequestsAndSimulationDoesNotMutate() {
        assertEquals(MAX, cell.insert("a", MAX, false));
        assertTrue(cell.isEmpty());
        cell.insert("a", MAX - 2, true);
        assertEquals(2, cell.insert("a", 10, false));
        assertEquals(2, cell.insert("a", 10, true));
        assertEquals(0, cell.insert("a", 1, true));
        assertEquals(MAX, cell.extract("a", MAX, false));
        assertEquals(MAX, cell.extract("a", MAX, false));
        assertFalse(cell.save(CellAmountsTest::encode).contains("bigAmounts"));
    }

    @Test
    public void upgradeAndOverflowRoundTrip() throws Exception {
        cell.insert("a", MAX, true);
        var legacy = cell.save(CellAmountsTest::encode);
        var upgraded = CellAmounts.load(legacy, tag -> tag.getString("name"), key -> 8).upgrade();
        assertEquals(MAX, upgraded.insert("a", MAX, false));
        assertSame(upgraded, upgraded.upgrade());
        for (int i = 0; i < 4; i++) assertEquals(MAX, upgraded.insert("a", MAX, true));
        upgraded.insert("b", 37, true);
        var bytes = new ByteArrayOutputStream();
        NbtIo.writeCompressed(upgraded.save(CellAmountsTest::encode), bytes);
        var loaded = CellAmounts.load(NbtIo.readCompressed(new ByteArrayInputStream(bytes.toByteArray())),
                tag -> tag.getString("name"), key -> 8);
        assertSame(loaded, loaded.upgrade());
        var listed = new HashMap<String, Long>();
        loaded.collect(listed::put);
        assertEquals(Long.valueOf(MAX), listed.get("a"));
        assertEquals(Long.valueOf(37), listed.get("b"));
        for (int i = 0; i < 5; i++) assertEquals(MAX, loaded.extract("a", MAX, true));
        assertEquals(0, loaded.extract("a", MAX, true));
        assertEquals(37, loaded.extract("b", MAX, true));
        assertTrue(loaded.isEmpty());
    }

    @Test
    public void crossingBackIntoLongPreservesResidualAndBytes() {
        var cell = this.cell.upgrade();
        cell.insert("a", MAX, true);
        cell.insert("a", 17, true);
        assertEquals(MAX, cell.extract("a", MAX, false));
        assertEquals(MAX, cell.extract("a", MAX, true));
        assertEquals(17, cell.extract("a", MAX, false));
        assertEquals(17.0 / 8, cell.bytes(), 0);
        assertTrue(cell.save(CellAmountsTest::encode).contains("bigAmounts"));
        assertEquals(17, cell.extract("a", 18, true));
        assertEquals(0, cell.bytes(), 0);
    }
    @Test
    public void oneHashPerOperation() {
        class Key {
            int probes;
            public int hashCode() { probes++; return 42; }
        }
        var key = new Key();
        CellAmounts<Key> small = new LongCellAmounts<>(8, k -> 8);
        for (CellAmounts<Key> amounts : java.util.List.of(small, small.upgrade())) {
            amounts.insert(key, 1, true);
            key.probes = 0;
            assertEquals(5, amounts.insert(key, 5, true));
            assertEquals(1, key.probes);
            key.probes = 0;
            assertEquals(3, amounts.extract(key, 3, true));
            assertEquals(1, key.probes);
            assertEquals(3, amounts.extract(key, MAX, false));
            assertEquals(3, amounts.extract(key, MAX, true));
        }
    }
}
