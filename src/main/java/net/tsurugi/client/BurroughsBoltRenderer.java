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
import net.tsurugi.entity.BurroughsBolt;

/** The Burroughs bolt: a long steel shaft with a heavy head and four fins, about two blocks from tip to tail. */
public class BurroughsBoltRenderer extends EntityRenderer<BurroughsBolt> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "burroughs_bolt"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/burroughs_bolt.png");

    private final ModelPart body;

    public BurroughsBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.body = ctx.bakeLayer(LAYER);
    }

    /** The model's long axis is z, the point at +z. */
    public static LayerDefinition definition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("bolt", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, -1.5F, -16.0F, 3.0F, 3.0F, 28.0F)       // shaft
                .addBox(-2.5F, -2.5F, 12.0F, 5.0F, 5.0F, 6.0F)         // head
                .addBox(-1.0F, -1.0F, 18.0F, 2.0F, 2.0F, 5.0F)         // point
                .addBox(-0.5F, -0.5F, 23.0F, 1.0F, 1.0F, 3.0F)         // tip
                .addBox(-4.5F, -0.4F, -18.0F, 9.0F, 0.8F, 6.0F)        // fins
                .addBox(-0.4F, -4.5F, -18.0F, 0.8F, 9.0F, 6.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(BurroughsBolt e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.translate(0.0F, 0.2F, 0.0F);
        ps.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        ps.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        body.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), 15728880, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BurroughsBolt e) {
        return TEXTURE;
    }
}
