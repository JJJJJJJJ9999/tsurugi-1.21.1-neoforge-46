package net.tsurugi.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.tsurugi.TsurugiMod;
import net.tsurugi.item.TsurugiArmorItem;
import net.tsurugi.suit.Stat;
import net.tsurugi.suit.TsurugiSuit;

/**
 * The Tsurugi armour pieces in Tsurugi Storage say what the suit really gives you: the total (24, double for
 * Shinkai, less or more with a schematic) split between the four pieces the way 4 / 9 / 7 / 4 splits 24.
 */
@EventBusSubscriber(modid = TsurugiMod.MOD_ID, value = Dist.CLIENT)
public final class ArmorTooltip {
    private ArmorTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        if (!(e.getItemStack().getItem() instanceof TsurugiArmorItem piece)) return;
        Player p = Minecraft.getInstance().player;
        if (p == null) return;
        int stat = Stat.stat(p);
        double total = Stat.armor(stat, TsurugiSuit.variant(p));
        int base = switch (piece.getType()) {
            case HELMET -> 4;
            case CHESTPLATE -> 9;
            case LEGGINGS -> 7;
            default -> 4;
        };
        double value = total * base / 24.0;
        e.getToolTip().removeIf(c -> c.getContents() instanceof TranslatableContents tc
                && (tc.getKey().startsWith("attribute.modifier") || tc.getKey().startsWith("item.modifiers")));
        String text = Math.abs(value - Math.rint(value)) < 0.05 ? Long.toString(Math.round(value)) : String.format("%.1f", value);
        e.getToolTip().add(Component.translatable("tooltip.tsurugi.piece_armor", text).withStyle(ChatFormatting.BLUE));
    }
}
