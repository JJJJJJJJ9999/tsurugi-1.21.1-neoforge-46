package net.tsurugi.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.tsurugi.suit.TsurugiSuit;

public class TsurugiBriefcaseItem extends Item {
    public TsurugiBriefcaseItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            TsurugiSuit.toggle(sp);
            sp.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.tsurugi.briefcase.0").withStyle(net.minecraft.ChatFormatting.AQUA));
        int kind = net.tsurugi.suit.ItemData.get(stack, net.tsurugi.suit.Stat.KIND);
        if (net.tsurugi.suit.Stat.burroughsOf(kind)) {
            tips.add(Component.translatable("tooltip.tsurugi.briefcase.burroughs").withStyle(net.minecraft.ChatFormatting.WHITE));
        }
        if (net.tsurugi.suit.Stat.masamuneOf(kind)) {
            tips.add(Component.translatable("tooltip.tsurugi.briefcase.masamune").withStyle(net.minecraft.ChatFormatting.BLUE));
        }
        if (net.tsurugi.suit.Stat.shinkaiOf(kind)) {
            tips.add(Component.translatable("tooltip.tsurugi.briefcase.shinkai").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
        if (net.tsurugi.suit.Stat.statOf(kind) > 0) {
            tips.add(Component.translatable("tooltip.tsurugi.briefcase.stat",
                    Component.translatable("stat.tsurugi." + net.tsurugi.item.SchematicItem.NAMES[Math.min(3, net.tsurugi.suit.Stat.statOf(kind))]))
                    .withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        tips.add(Component.translatable("tooltip.tsurugi.briefcase.1"));
        tips.add(Component.translatable("tooltip.tsurugi.briefcase.2"));
        tips.add(Component.translatable("tooltip.tsurugi.briefcase.3"));
    }
}
