package appeng.api.stacks;

import java.util.HashMap;

public final class KeyCounter {
    private final HashMap<AEKey, Long> counts = new HashMap<>();

    public long get(AEKey key) {
        return counts.getOrDefault(key, 0L);
    }

    public void set(AEKey key, long value) {
        counts.put(key, value);
    }
}
