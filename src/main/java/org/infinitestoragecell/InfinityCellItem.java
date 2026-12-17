package org.infinitestoragecell;

import appeng.api.stacks.AEKeyType;
import com.google.common.base.Preconditions;
import lombok.Getter;
import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.infinitestoragecell.storage.InfinityCellInventory;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;

@Getter
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class InfinityCellItem extends Item {

    @Nullable
    private final AEKeyType keyType;

    private final boolean big;

    public InfinityCellItem(@Nullable AEKeyType keyType) {
        this(keyType, false);
    }

    public boolean isBig() {
        return big;
    }

    public InfinityCellItem(@Nullable AEKeyType keyType, boolean big) {
        super(new Properties().stacksTo(1).fireResistant());
        this.keyType = keyType;
        this.big = big;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        Preconditions.checkArgument(stack.getItem() == this);
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.hasUUID("uuid")) {
            tooltip.add(Component.literal("UUID: ").withStyle(ChatFormatting.GRAY).append(Component.literal(tag.getUUID("uuid").toString()).withStyle(ChatFormatting.AQUA)));
            if (tag.contains("bytes")) {
                String bytes = InfinityCellInventory.formatDouble(tag.getDouble("bytes"));
                tooltip.add(Component.literal("Byte: ").withStyle(ChatFormatting.GRAY).append(Component.literal(bytes).withStyle(ChatFormatting.GREEN)));
            }
        }
    }
}
