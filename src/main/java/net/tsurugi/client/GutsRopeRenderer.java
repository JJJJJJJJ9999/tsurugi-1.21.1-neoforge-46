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
import net.tsurugi.entity.GutsRope;

/**
 * The intestines of Gutted Like a Fish: a pink-red coil of gut, three turns of a helix of 24 fat segments, wound
 * round a 2.4 block tall space with two loose ends hanging off the top. It twitches a little and flashes when cut.
 */
public class GutsRopeRenderer extends EntityRenderer<GutsRope> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "guts_rope"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/guts_rope.png");
    private static final int SEGMENTS = 24;
    private static final float RADIUS = 10.0F;

    private final ModelPart root;

    public GutsRopeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.root = ctx.bakeLayer(LAYER);
        this.shadowRadius = 0.0F;
    }

    public static LayerDefinition definition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        for (int i = 0; i < SEGMENTS; i++) {
            float a = i * (3.0F * Mth.TWO_PI / SEGMENTS);
            float y = 22.0F - i * 1.6F; // model space is y-down: the coil climbs
            r.addOrReplaceChild("g" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -2.5F, -2.5F, 9.0F, 5.0F, 5.0F),
                    PartPose.offsetAndRotation(Mth.cos(a) * RADIUS, y, Mth.sin(a) * RADIUS, 0.0F, -a - Mth.HALF_PI, 0.0F));
        }
        r.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(Mth.cos(0.0F) * RADIUS, -15.0F, 0.0F, 0.9F, 0.0F, 0.0F));
        r.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 8.0F),
                PartPose.offsetAndRotation(-RADIUS, 19.0F, 0.0F, -0.9F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public void render(GutsRope e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float age = e.tickCount + partial;
        root.getChild("tail1").xRot = 0.9F + Mth.sin(age * 0.15F) * 0.25F;
        root.getChild("tail2").xRot = -0.9F + Mth.sin(age * 0.17F + 1.0F) * 0.25F;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(age * 1.5F)); // writhing slowly
        ps.scale(-1.0F, -1.0F, 1.0F);
        ps.translate(0.0F, -1.501F, 0.0F);
        root.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.pack(0.0F, e.hurtTime > 0));
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(GutsRope e) {
        return TEXTURE;
    }
}
