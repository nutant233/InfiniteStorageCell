package org.infinitestoragecell;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.util.List;

public class InfinityCellItem extends Item {
    @Nullable private final AEKeyType keyType;

    public InfinityCellItem(@Nullable AEKeyType keyType) {
        super(new Properties().tab(CreativeModeTab.TAB_MISC).stacksTo(1).fireResistant());
        this.keyType = keyType;
    }

    public boolean isBig() {
        return this == InfiniteStorageCell.INFINITY_BIG_CELL.get();
    }

    public boolean accepts(AEKey key) {
        return keyType == null || keyType.contains(key);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        var tag = stack.getTag();
        if (tag != null && tag.hasUUID("uuid")) {
            tooltip.add(new TextComponent("UUID: " + tag.getUUID("uuid")).withStyle(ChatFormatting.AQUA));
            tooltip.add(new TextComponent(new DecimalFormat("#,##0.###").format(tag.getDouble("bytes")) + " B")
                    .withStyle(ChatFormatting.GREEN));
        }
    }
}
