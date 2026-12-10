package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.tsurugi.TsurugiMod;
import net.tsurugi.entity.BurroughsRifles;

/** William Burroughs' true form: six rifles in a row, floating and turning together to aim. */
public class BurroughsRiflesRenderer extends EntityRenderer<BurroughsRifles> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "burroughs_rifles"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/burroughs_rifles.png");

    private final ModelPart body;

    public BurroughsRiflesRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.body = ctx.bakeLayer(LAYER);
        this.shadowRadius = 0.0F;
    }

    public static LayerDefinition definition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        for (int i = 0; i < BurroughsRifles.RIFLES; i++) {
            float x = (i - (BurroughsRifles.RIFLES - 1) / 2.0F) * 7.2F;
            PartDefinition gun = r.addOrReplaceChild("rifle" + i, CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 8.0F)          // receiver
                    .addBox(-0.5F, -0.5F, -14.0F, 1.0F, 1.0F, 10.0F)         // barrel
                    .addBox(-0.5F, -3.0F, -3.0F, 1.0F, 1.5F, 5.0F)           // scope
                    .addBox(-0.5F, 1.5F, -2.0F, 1.0F, 4.0F, 2.0F),           // magazine
                    PartPose.offset(x, 8.0F, 0.0F));
            gun.addOrReplaceChild("stock", CubeListBuilder.create().texOffs(32, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 3.0F, 8.0F),
                    PartPose.offset(0.0F, 0.5F, 4.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(BurroughsRifles e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float age = e.tickCount + partial;
        ps.pushPose();
        ps.translate(0.0F, 0.1F + Mth.sin(age * 0.1F) * 0.03F, 0.0F);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
        ps.translate(0.0F, 0.4F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        ps.scale(-1.0F, -1.0F, 1.0F);
        ps.translate(0.0F, -0.5F, 0.0F);
        body.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BurroughsRifles e) {
        return TEXTURE;
    }
}
