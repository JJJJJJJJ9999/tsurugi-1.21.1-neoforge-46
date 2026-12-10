package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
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
import net.tsurugi.entity.BurroughsRifles;

/**
 * A cello case, one and a half times the player's height, on the player's back while Burroughs' rifles are out: the threads are
 * tied to it. When the rifles are told to stay, the case is set down on the floor (drawn by the rack instead).
 */
public class BurroughsCaseLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "burroughs_case"), "main");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/burroughs_case.png");

    /** The case is one and a half times the player's height (1.8 x 1.5 = 2.7 blocks); the model itself is 22 pixels tall. */
    public static final float SCALE = 2.7F * 16.0F / 22.0F;
    public static final ResourceLocation TEXTURE_LOCATION = TEXTURE;

    private final ModelPart root;

    public BurroughsCaseLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) {
        super(parent);
        this.root = root.getChild("case");
    }

    /** Body space: shoulders at y 0, the back is +z. A cello's shape: wide lower bout, narrower upper, a neck. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("case", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, 14.0F, 2.0F, 10.0F, 10.0F, 4.0F)    // lower bout (its bottom is the player's feet)
                .texOffs(0, 0).addBox(-3.5F, 7.0F, 2.0F, 7.0F, 8.0F, 4.0F)       // upper bout
                .texOffs(0, 0).addBox(-1.5F, 2.0F, 3.0F, 3.0F, 5.0F, 2.0F)       // neck
                .texOffs(0, 16).addBox(-4.0F, 18.5F, 5.9F, 8.0F, 1.0F, 0.3F)     // brass strap
                .texOffs(0, 16).addBox(-2.5F, 11.5F, 5.9F, 5.0F, 1.0F, 0.3F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean out = false;
        for (BurroughsRifles r : mc.level.getEntitiesOfClass(BurroughsRifles.class, player.getBoundingBox().inflate(64.0))) {
            if (r.getOwnerEntityId() == player.getId() && !r.isCaseDown()) {
                out = true;
                break;
            }
        }
        if (!out) return;
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        ps.translate(0.0F, 24.0F / 16.0F, 2.0F / 16.0F); // grow from the soles of the feet, off the player's back
        ps.scale(SCALE, SCALE, SCALE);
        ps.translate(0.0F, -24.0F / 16.0F, -2.0F / 16.0F);
        root.render(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
}
