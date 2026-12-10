package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.tsurugi.TsurugiMod;
import net.tsurugi.suit.TsurugiSuit;

/** William Burroughs' armoured arms: a whole crossbow on the left forearm and a long wristblade sword on the right. */
public class BurroughsArmsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "burroughs_arms"), "main");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/burroughs_arms.png");

    private final ModelPart right;
    private final ModelPart left;

    public BurroughsArmsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) {
        super(parent);
        this.right = root.getChild("right");
        this.left = root.getChild("left");
    }

    /** Arm space: shoulder pivot at the origin, the arm hangs along +y, forward is -z. Silver at v 0, violin wood at v 32. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        // right: wrist cuff, hand guard and a 22-long blade
        r.addOrReplaceChild("right", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, 4.0F, -2.5F, 5.0F, 6.0F, 5.0F)          // cuff
                .texOffs(0, 32).addBox(-3.0F, 5.0F, -4.5F, 4.0F, 4.0F, 2.0F)          // wooden grip block
                .texOffs(0, 0).addBox(-3.5F, 4.0F, -6.0F, 5.0F, 6.0F, 1.5F)           // guard
                .texOffs(0, 0).addBox(-1.5F, 5.0F, -30.0F, 1.0F, 4.0F, 24.0F),        // blade
                PartPose.ZERO);
        // left: cuff, a stock of violin wood, and the bow limbs across the front with a bolt on the rail
        r.addOrReplaceChild("left", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, 4.0F, -2.5F, 5.0F, 6.0F, 5.0F)          // cuff
                .texOffs(0, 32).addBox(0.5F, 5.5F, -12.0F, 2.0F, 3.0F, 10.0F)        // stock
                .texOffs(0, 0).addBox(-3.5F, 6.0F, -12.5F, 10.0F, 1.5F, 2.0F)        // limbs
                .texOffs(0, 0).addBox(-3.5F, 5.0F, -12.5F, 1.0F, 3.5F, 2.0F)
                .texOffs(0, 0).addBox(5.5F, 5.0F, -12.5F, 1.0F, 3.5F, 2.0F)
                .texOffs(0, 0).addBox(1.0F, 4.0F, -14.0F, 1.0F, 1.5F, 11.0F),         // loaded bolt
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!TsurugiSuit.isPiloting(player) || player.isInvisible() || !TsurugiSuit.isBurroughs(player)) return;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        ps.pushPose();
        getParentModel().rightArm.translateAndRotate(ps);
        right.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
        ps.pushPose();
        getParentModel().leftArm.translateAndRotate(ps);
        left.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
}
