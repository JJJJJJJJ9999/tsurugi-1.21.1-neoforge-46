package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.tsurugi.TsurugiMod;
import net.tsurugi.entity.MasamuneScorpion;

/**
 * Masamune's true form: a black armoured scorpion with glowing cyan eyes, two blade-like plates on its back, eight
 * jointed legs and a long tail that curls over its body to a stinger. The model is built in pixels of 1/10 block
 * (see SCALE); the body is 12 wide and 16 long, the tail rises about 3 blocks. The eyes are a second layer drawn
 * with the "eyes" render type so they glow.
 */
public class MasamuneScorpionRenderer extends EntityRenderer<MasamuneScorpion> {
    public static final ModelLayerLocation BODY_LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "masamune_scorpion"), "main");
    public static final ModelLayerLocation EYES_LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "masamune_scorpion"), "eyes");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/masamune_scorpion.png");
    /** Model pixels to blocks (16 px = 1 block would be 1.0). */
    private static final float SCALE = 1.6F;
    private static final int TAIL = 9;
    private static final float TAIL_CURL = 0.38F;
    private static final float[] LEG_Z = {-6.0F, -2.0F, 2.0F, 6.0F};
    private static final float[] LEG_YAW = {0.55F, 0.2F, -0.2F, -0.55F};

    private final ModelPart body;
    private final ModelPart eyes;

    public MasamuneScorpionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.body = ctx.bakeLayer(BODY_LAYER);
        this.eyes = ctx.bakeLayer(EYES_LAYER);
        this.shadowRadius = 1.4F;
    }

    public static LayerDefinition bodyDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -3.0F, -8.0F, 12.0F, 6.0F, 16.0F), PartPose.offset(0.0F, 17.0F, 2.0F));
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -2.5F, -6.0F, 8.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 17.0F, -6.0F));
        r.addOrReplaceChild("plate_r", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -0.5F, -7.0F, 7.0F, 1.0F, 14.0F),
                PartPose.offsetAndRotation(-1.0F, 13.5F, 2.0F, 0.0F, 0.0F, -0.3F));
        r.addOrReplaceChild("plate_l", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -0.5F, -7.0F, 7.0F, 1.0F, 14.0F),
                PartPose.offsetAndRotation(1.0F, 13.5F, 2.0F, 0.0F, 0.0F, 0.3F));
        for (int i = 0; i < 4; i++) {
            PartDefinition r1 = r.addOrReplaceChild("legr" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(-5.0F, 17.0F, LEG_Z[i], 0.0F, LEG_YAW[i], 0.5F));
            r1.addOrReplaceChild("low", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F),
                    PartPose.offsetAndRotation(-7.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2F));
            PartDefinition l1 = r.addOrReplaceChild("legl" + i, CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(5.0F, 17.0F, LEG_Z[i], 0.0F, -LEG_YAW[i], -0.5F));
            l1.addOrReplaceChild("low", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F),
                    PartPose.offsetAndRotation(7.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2F));
        }
        // the tail: nested segments, each curled a little further than the one before, thinning out to a stinger
        PartDefinition parent = r;
        float w = 5.0F;
        for (int i = 0; i < TAIL; i++) {
            parent = parent.addOrReplaceChild("tail" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-w / 2.0F, -w / 2.0F, 0.0F, w, w, 6.0F),
                    i == 0 ? PartPose.offsetAndRotation(0.0F, 16.0F, 9.0F, 0.25F, 0.0F, 0.0F) : PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, TAIL_CURL, 0.0F, 0.0F));
            w = Math.max(2.0F, w - 0.35F);
        }
        PartDefinition sting = parent.addOrReplaceChild("sting", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.45F, 0.0F, 0.0F));
        sting.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.5F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition eyesDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("eye_r", CubeListBuilder.create().texOffs(96, 48).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-2.2F, 16.5F, -12.1F, 0.0F, 0.0F, 0.35F));
        r.addOrReplaceChild("eye_l", CubeListBuilder.create().texOffs(96, 48).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(2.2F, 16.5F, -12.1F, 0.0F, 0.0F, -0.35F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(MasamuneScorpion e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float age = e.tickCount + partial;
        float walk = e.walkAnimation.position(partial);
        float amount = Math.min(1.0F, e.walkAnimation.speed(partial) * 2.0F);
        for (int i = 0; i < 4; i++) {
            float phase = walk * 1.2F + (i % 2 == 0 ? 0.0F : Mth.PI) + i * 0.6F;
            float swing = Mth.cos(phase) * 0.45F * amount;
            float lift = Math.max(0.0F, Mth.sin(phase)) * 0.35F * amount;
            ModelPart r = body.getChild("legr" + i);
            ModelPart l = body.getChild("legl" + i);
            r.yRot = LEG_YAW[i] + swing;
            l.yRot = -LEG_YAW[i] + swing;
            r.zRot = 0.5F + lift;
            l.zRot = -0.5F - lift;
        }
        // the tail sways, and lashes forward over the head when it stings
        float lash = Mth.sin(e.getAttackAnim(partial) * Mth.PI);
        ModelPart seg = body;
        for (int i = 0; i < TAIL; i++) {
            seg = seg.getChild("tail" + i);
            float base = i == 0 ? 0.25F : TAIL_CURL;
            seg.xRot = base + Mth.sin(age * 0.09F + i * 0.45F) * 0.035F + lash * (i == 0 ? 0.0F : 0.18F);
        }
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
        ps.scale(-SCALE, -SCALE, SCALE);
        ps.translate(0.0F, -1.501F, 0.0F);
        body.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        eyes.render(ps, buf.getBuffer(RenderType.eyes(TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MasamuneScorpion e) {
        return TEXTURE;
    }
}
