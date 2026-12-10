package net.tsurugi.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ItemInteractionResult;
import net.tsurugi.ModItems;
import net.tsurugi.item.VesselItem;

/**
 * The Tsurugi vessel as a placed block. SOUL=true when it was placed from a vessel that has a soul in it.
 * Right-click a soul vessel while holding a briefcase: the soul moves into the briefcase and the block vanishes.
 */
public class VesselBlock extends Block {
    public static final BooleanProperty SOUL = BooleanProperty.create("soul");
    /** Stat * 2 + shinkai (+ 8 for Masamune), carried from the soul vessel item to the briefcase. */
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 31);
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 14.0, 12.0);

    public VesselBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(SOUL, false).setValue(KIND, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SOUL, KIND);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        boolean soul = c.getItemInHand().getItem() instanceof VesselItem v && v.hasSoul();
        int kind = soul ? (net.tsurugi.suit.ItemData.get(c.getItemInHand(), net.tsurugi.suit.Stat.KIND)
                | (c.getItemInHand().getItem() instanceof VesselItem vi && vi.isShinkai() ? 1 : 0)
                | (c.getItemInHand().getItem() instanceof VesselItem vm && vm.isMasamune() ? net.tsurugi.suit.Stat.MASAMUNE_BIT : 0)
                | (c.getItemInHand().getItem() instanceof VesselItem vb && vb.isBurroughs() ? net.tsurugi.suit.Stat.BURROUGHS_BIT : 0)) & 31 : 0;
        return defaultBlockState().setValue(SOUL, soul).setValue(KIND, kind);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos pos, Player p, InteractionHand h, BlockHitResult hit) {
        InteractionResult r = bind(s, l, pos, p);
        return r == InteractionResult.PASS ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        return bind(s, l, pos, p);
    }

    /** Only an unassigned briefcase works here, in either hand, and only on a vessel with a soul in it. */
    private InteractionResult bind(BlockState s, Level l, BlockPos pos, Player p) {
        InteractionHand hand = unassigned(p.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : unassigned(p.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        if (hand == null) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.sidedSuccess(true);
        boolean violin = p.getItemInHand(hand).is(ModItems.VIOLIN_CASE_UNASSIGNED.get());
        if (!s.getValue(SOUL)) {
            p.displayClientMessage(Component.translatable("msg.tsurugi.vessel.empty").withStyle(ChatFormatting.YELLOW), true);
        } else if (net.tsurugi.suit.Stat.burroughsOf(s.getValue(KIND)) != violin) {
            // William Burroughs's vessel only takes a violin case, and a violin case only fits her vessel
            p.displayClientMessage(Component.translatable(violin ? "msg.tsurugi.vessel.not_violin" : "msg.tsurugi.vessel.needs_violin")
                    .withStyle(ChatFormatting.RED), true);
        } else {
            ItemStack nb = new ItemStack(violin ? ModItems.VIOLIN_CASE.get() : ModItems.BRIEFCASE.get());
            if (s.getValue(KIND) != 0) net.tsurugi.suit.ItemData.set(nb, net.tsurugi.suit.Stat.KIND, s.getValue(KIND));
            p.setItemInHand(hand, nb);
            ServerLevel sl = (ServerLevel) l;
            sl.removeBlock(pos, false);
            sl.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 30, 0.2, 0.5, 0.2, 0.06);
            sl.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.2F, 1.0F);
            p.displayClientMessage(Component.translatable("msg.tsurugi.vessel.bound").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(false);
    }

    private static boolean unassigned(ItemStack s) {
        return s.is(ModItems.BRIEFCASE_UNASSIGNED.get()) || s.is(ModItems.VIOLIN_CASE_UNASSIGNED.get());
    }

    /** A soul vessel with a variant / stat keeps it when broken (the loot table only covers the plain one). */
    @Override
    public BlockState playerWillDestroy(Level l, BlockPos pos, BlockState s, Player p) {
        dropKind(l, pos, s, p);
        return super.playerWillDestroy(l, pos, s, p);
    }

    private static void dropKind(Level l, BlockPos pos, BlockState s, Player p) {
        if (l.isClientSide || p.isCreative() || !s.getValue(SOUL) || s.getValue(KIND) == 0) return;
        int kind = s.getValue(KIND);
        ItemStack st = new ItemStack(net.tsurugi.suit.Stat.burroughsOf(kind) ? ModItems.SOUL_VESSEL_BURROUGHS.get()
                : net.tsurugi.suit.Stat.masamuneOf(kind) ? ModItems.SOUL_VESSEL_MASAMUNE.get()
                : (kind & 1) != 0 ? ModItems.SOUL_VESSEL_SHINKAI.get() : ModItems.SOUL_VESSEL.get());
        net.tsurugi.suit.ItemData.set(st, net.tsurugi.suit.Stat.KIND, kind);
        Block.popResource(l, pos, st);
    }
}
