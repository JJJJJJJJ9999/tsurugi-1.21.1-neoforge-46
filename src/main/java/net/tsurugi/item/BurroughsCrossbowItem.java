package net.tsurugi.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.ModEntities;
import net.tsurugi.entity.BurroughsBolt;
import net.tsurugi.suit.BurroughsAim;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;

/**
 * William Burroughs' left arm. It winds up and loads like a normal crossbow (hold to load, click to fire; held in
 * either hand) but needs no arrows: it looses a long steel bolt that does 75 damage and homes in for 3 seconds. The
 * bolt flies at the target you are locked onto, else the nearest hostile mob, else where you look. It cannot break.
 */
public class BurroughsCrossbowItem extends CrossbowItem {
    public static final int CHARGE_TICKS = 25;

    public BurroughsCrossbowItem(Properties props) {
        super(props.fireResistant()); // lava cannot destroy a Tsurugi part
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (CrossbowItem.isCharged(stack)) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) fire(level, sp, stack);
            return InteractionResultHolder.consume(stack);
        }
        player.startUsingItem(hand); // no ammo needed
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide || CrossbowItem.isCharged(stack)) return;
        if (entity.getTicksUsingItem() >= CHARGE_TICKS) {
            setLoaded(stack, true);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.4F, 0.6F);
        }
    }

    private static void fire(Level level, ServerPlayer p, ItemStack stack) {
        LivingEntity t = BurroughsAim.pick(p);
        Vec3 look = p.getLookAngle();
        Vec3 from = p.getEyePosition().add(look.scale(1.2)).add(0.0, -0.2, 0.0);
        Vec3 dir = t != null ? t.getBoundingBox().getCenter().subtract(from).normalize() : look;
        BurroughsBolt b = ModEntities.BURROUGHS_BOLT.get().create(level);
        if (b != null) {
            b.setOwner(p);
            b.moveTo(from.x, from.y, from.z);
            b.setDeltaMovement(dir.scale(BurroughsBolt.SPEED));
            b.setHomingTarget(t);
            level.addFreshEntity(b);
        }
        setLoaded(stack, false);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static void setLoaded(ItemStack stack, boolean loaded) {
        stack.set(DataComponents.CHARGED_PROJECTILES, loaded ? ChargedProjectiles.of(List.of(new ItemStack(Items.ARROW))) : ChargedProjectiles.EMPTY);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.tsurugi.burroughs_crossbow.1").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("tooltip.tsurugi.burroughs_crossbow.2").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("tooltip.tsurugi.suit"));
    }
}
