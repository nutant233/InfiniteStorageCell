package appeng.api.stacks;

import net.minecraft.nbt.CompoundTag;

// Minimal key fixture for exercising the real storage classes without starting Forge.
public record AEKey(int id) {
    public int getAmountPerByte() {
        return 8;
    }

    public CompoundTag toTagGeneric() {
        var tag = new CompoundTag();
        tag.putInt("id", id);
        return tag;
    }

    public static AEKey fromTagGeneric(CompoundTag tag) {
        return new AEKey(tag.getInt("id"));
    }
}
