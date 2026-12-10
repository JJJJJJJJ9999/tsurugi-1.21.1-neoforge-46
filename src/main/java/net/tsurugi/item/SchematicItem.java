package net.tsurugi.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.tsurugi.suit.ItemData;
import net.tsurugi.suit.Stat;

/** Made from 4 paper. Right-click to pick what the Tsurugi favours; place it in a vested villager's slot to apply it. */
public class SchematicItem extends Item {
    public static final String[] NAMES = {"none", "speed", "strength", "defense"};

    public SchematicItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) net.tsurugi.client.ClientHooks.openSchematic();
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Server side: write the picked stat onto the schematic the player is holding. */
    public static void choose(Player p, int stat) {
        if (stat < 0 || stat > 3) return;
        ItemStack s = p.getMainHandItem().getItem() instanceof SchematicItem ? p.getMainHandItem()
                : p.getOffhandItem().getItem() instanceof SchematicItem ? p.getOffhandItem() : ItemStack.EMPTY;
        if (s.isEmpty()) return;
        ItemData.set(s, Stat.STAT, stat);
        p.displayClientMessage(Component.translatable("msg.tsurugi.schematic.set",
                Component.translatable("stat.tsurugi." + NAMES[stat])).withStyle(ChatFormatting.AQUA), true);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return ItemData.get(stack, Stat.STAT) != 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.tsurugi.schematic.1").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("tooltip.tsurugi.schematic.2").withStyle(ChatFormatting.GRAY));
        int st = Math.max(0, Math.min(3, ItemData.get(stack, Stat.STAT)));
        tips.add(Component.translatable("gui.tsurugi.schematic.current",
                Component.translatable("stat.tsurugi." + NAMES[st])).withStyle(ChatFormatting.AQUA));
    }
}
