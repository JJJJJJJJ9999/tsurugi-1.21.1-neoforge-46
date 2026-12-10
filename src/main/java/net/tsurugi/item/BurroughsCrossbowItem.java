package net.tsurugi.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * William Burroughs's left arm. A normal crossbow (usable in either hand slot) that cannot break and can only exist while the suit is on.
 * Its bolts are aimed at the locked-on target, or else the nearest enemy, when they leave it (see SuitEvents).
 */
public class BurroughsCrossbowItem extends CrossbowItem {
    public BurroughsCrossbowItem(Properties props) {
        super(props.fireResistant()); // lava cannot destroy a Tsurugi part
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tips, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, tips, flag);
        tips.add(Component.translatable("tooltip.tsurugi.burroughs_crossbow.1").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("tooltip.tsurugi.burroughs_crossbow.2").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("tooltip.tsurugi.suit"));
    }
}
