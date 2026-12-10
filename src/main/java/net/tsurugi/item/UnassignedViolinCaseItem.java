package net.tsurugi.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A violin case that is not assigned yet: it does nothing until used on William Burroughs's vessel with a soul in it. */
public class UnassignedViolinCaseItem extends Item {
    public UnassignedViolinCaseItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.tsurugi.violin_unassigned.1").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("tooltip.tsurugi.violin_unassigned.2").withStyle(ChatFormatting.GRAY));
    }
}
