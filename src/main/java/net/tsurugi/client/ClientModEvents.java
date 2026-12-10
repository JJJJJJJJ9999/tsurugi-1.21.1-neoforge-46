package net.tsurugi.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.tsurugi.TsurugiMod;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = TsurugiMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    public static final KeyMapping BOOST = new KeyMapping("key.tsurugi.boost",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.tsurugi");
    public static final KeyMapping TOGGLE = new KeyMapping("key.tsurugi.toggle",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.tsurugi");
    public static final KeyMapping ESP = new KeyMapping("key.tsurugi.esp",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.tsurugi");

    public static final KeyMapping CANNON = new KeyMapping("key.tsurugi.cannon",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.tsurugi");

    public static final KeyMapping STORAGE = new KeyMapping("key.tsurugi.storage",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.tsurugi");

    public static final KeyMapping LOCK = new KeyMapping("key.tsurugi.lock",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, "key.categories.tsurugi");

    public static final KeyMapping WHEEL = new KeyMapping("key.tsurugi.wheel",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, "key.categories.tsurugi");

    /** U: the Shinkai move wheel. V: use the selected move. */
    public static final KeyMapping MOVES = new KeyMapping("key.tsurugi.moves",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, "key.categories.tsurugi");
    public static final KeyMapping USE_MOVE = new KeyMapping("key.tsurugi.usemove",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.tsurugi");

    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) {
        e.register(net.tsurugi.ModMenus.STORAGE.get(), TsurugiStorageScreen::new);
        e.register(net.tsurugi.ModMenus.NPC_SLOT.get(), NpcSlotScreen::new);
    }

    @SubscribeEvent
    public static void clientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            StanceAnimations.register();
            var xb = net.tsurugi.ModItems.BURROUGHS_CROSSBOW.get();
            net.minecraft.client.renderer.item.ItemProperties.register(xb, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull"),
                (stack, level, entity, seed) -> entity == null || net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 0.0F : Math.min(1.0F, entity.getTicksUsingItem() / 25.0F));
            net.minecraft.client.renderer.item.ItemProperties.register(xb, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack && !net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1.0F : 0.0F);
            net.minecraft.client.renderer.item.ItemProperties.register(xb, net.minecraft.resources.ResourceLocation.withDefaultNamespace("charged"),
                (stack, level, entity, seed) -> entity != null && net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1.0F : 0.0F);
            net.minecraft.client.renderer.item.ItemProperties.register(net.tsurugi.ModItems.BLADE.get(), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "shinkai"),
                (stack, level, entity, seed) -> entity instanceof net.minecraft.world.entity.player.Player pl && net.tsurugi.suit.TsurugiSuit.isShinkai(pl) ? 1.0F : 0.0F);
            net.minecraft.client.renderer.item.ItemProperties.register(net.tsurugi.ModItems.BLADE.get(), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "stance"),
                (stack, level, entity, seed) -> entity instanceof net.minecraft.world.entity.player.Player ? (float) ClientStances.get(entity) : 0.0F);
        });
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(net.tsurugi.ModEntities.SOLDIER.get(), ctx -> new MobTsurugiRenderer<>(ctx, "rokuhara_soldier", 1.0F, 0, true));
        e.registerEntityRenderer(net.tsurugi.ModEntities.ENEMY.get(), ctx -> new MobTsurugiRenderer<>(ctx, "enemy_tsurugi", 1.2F, 1, false));
        e.registerEntityRenderer(net.tsurugi.ModEntities.GHQ_MUSHA.get(), ctx -> new MobTsurugiRenderer<>(ctx, "enemy_tsurugi", 1.2F, 1, false, true, "_ghq"));
        e.registerEntityRenderer(net.tsurugi.ModEntities.MASAMUNE_STUDENT.get(), ctx -> new MobTsurugiRenderer<>(ctx, "enemy_tsurugi", 1.2F, 1, false, true));
        e.registerEntityRenderer(net.tsurugi.ModEntities.MASAMUNE.get(), ctx -> new MobTsurugiRenderer<>(ctx, "masamune_blacksmith", 1.25F, 3, false, true));
        e.registerEntityRenderer(net.tsurugi.ModEntities.SHINKAI.get(), ctx -> new ShinkaiCentipedeRenderer<>(ctx, true));
        e.registerEntityRenderer(net.tsurugi.ModEntities.MASAMUNE_SCORPION.get(), MasamuneScorpionRenderer::new);
        e.registerEntityRenderer(net.tsurugi.ModEntities.BURROUGHS_RIFLES.get(), BurroughsRiflesRenderer::new);
        e.registerEntityRenderer(net.tsurugi.ModEntities.BURROUGHS_BOLT.get(), BurroughsBoltRenderer::new);
        e.registerEntityRenderer(net.tsurugi.ModEntities.GUTS_ROPE.get(), GutsRopeRenderer::new);
        e.registerEntityRenderer(net.tsurugi.ModEntities.SHINKAI_SEGMENT.get(), ctx -> new ShinkaiCentipedeRenderer<>(ctx, false));
        e.registerEntityRenderer(net.tsurugi.ModEntities.BLACKSMITH.get(), ctx -> new MobTsurugiRenderer<>(ctx, "shinkai_blacksmith", 1.2F, 2, false));
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        e.register(BOOST);
        e.register(TOGGLE);
        e.register(ESP);
        e.register(CANNON);
        e.register(STORAGE);
        e.register(LOCK);
        e.register(WHEEL);
        e.register(MOVES);
        e.register(USE_MOVE);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(BoosterLayer.LAYER, BoosterLayer::createLayer);
        e.registerLayerDefinition(BoosterLayer.MOB_LAYER, () -> BoosterLayer.createLayer(10.0F));
        e.registerLayerDefinition(ShinkaiCentipedeRenderer.HEAD_LAYER, ShinkaiCentipedeRenderer::headDefinition);
        e.registerLayerDefinition(ShinkaiCentipedeRenderer.SEGMENT_LAYER, ShinkaiCentipedeRenderer::segmentDefinition);
        e.registerLayerDefinition(ShinkaiCrest.LAYER, ShinkaiCrest::definition);
        e.registerLayerDefinition(GutsRopeRenderer.LAYER, GutsRopeRenderer::definition);
        e.registerLayerDefinition(MasamuneScorpionRenderer.BODY_LAYER, MasamuneScorpionRenderer::bodyDefinition);
        e.registerLayerDefinition(MasamuneScorpionRenderer.EYES_LAYER, MasamuneScorpionRenderer::eyesDefinition);
        e.registerLayerDefinition(ArmCannonLayer.LAYER, ArmCannonLayer::createLayer);
        e.registerLayerDefinition(BurroughsCaseLayer.LAYER, BurroughsCaseLayer::createLayer);
        e.registerLayerDefinition(BurroughsRiflesRenderer.LAYER, BurroughsRiflesRenderer::definition);
        e.registerLayerDefinition(BurroughsBoltRenderer.LAYER, BurroughsBoltRenderer::definition);
        e.registerLayerDefinition(TsurugiArmorLayer.OUTER_TIGHT, () -> TsurugiArmorLayer.definition(TsurugiArmorLayer.GROW_OUTER_TIGHT));
        e.registerLayerDefinition(TsurugiArmorLayer.OUTER_WIDE, () -> TsurugiArmorLayer.definition(TsurugiArmorLayer.GROW_OUTER_WIDE));
        e.registerLayerDefinition(TsurugiArmorLayer.INNER_TIGHT, () -> TsurugiArmorLayer.definition(TsurugiArmorLayer.GROW_INNER_TIGHT));
        e.registerLayerDefinition(TsurugiArmorLayer.VILLAGER_BODY, () -> TsurugiArmorLayer.definition(TsurugiArmorLayer.GROW_VILLAGER));
        e.registerLayerDefinition(TsurugiArmorLayer.INNER_WIDE, () -> TsurugiArmorLayer.definition(TsurugiArmorLayer.GROW_INNER_WIDE));
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers e) {
        Object vr = e.getRenderer(net.minecraft.world.entity.EntityType.VILLAGER);
        if (vr instanceof net.minecraft.client.renderer.entity.VillagerRenderer r) {
            r.addLayer(new VillagerArmorLayer(r, e.getEntityModels()));
        }
        for (var skin : e.getSkins()) {
            EntityRenderer<? extends Player> renderer = e.getSkin(skin);
            if (renderer instanceof PlayerRenderer pr) {
                pr.addLayer(new BoosterLayer(pr, e.getEntityModels().bakeLayer(BoosterLayer.LAYER)));
                pr.addLayer(new ArmCannonLayer(pr, e.getEntityModels().bakeLayer(ArmCannonLayer.LAYER)));
                pr.addLayer(new BurroughsCaseLayer(pr, e.getEntityModels().bakeLayer(BurroughsCaseLayer.LAYER)));
                pr.addLayer(new TsurugiArmorLayer(pr, e.getEntityModels())); // last, so it draws over the player's own armour
            }
        }
    }
}
