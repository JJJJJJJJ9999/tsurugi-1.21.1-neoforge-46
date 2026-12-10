package net.tsurugi.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** One of Shinkai's five artifacts. Crafting material only. */
public class ArtifactItem extends Item {
    private final String tip;

    public ArtifactItem(Properties props) {
        this(props, "tooltip.tsurugi.artifact");
    }

    public ArtifactItem(Properties props, String tip) {
        super(props.fireResistant()); // lava cannot destroy a Tsurugi part
        this.tip = tip;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable(tip).withStyle(ChatFormatting.GRAY));
    }
}
