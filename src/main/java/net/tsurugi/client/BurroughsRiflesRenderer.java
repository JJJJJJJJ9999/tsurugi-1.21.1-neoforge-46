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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.tsurugi.TsurugiMod;
import net.tsurugi.entity.BurroughsRifles;

/**
 * William Burroughs' true form: six rifles spread wide behind the player, each bobbing gently and tied by a thread to
 * the cello case on the player's back. The whole rack turns together to aim.
 */
public class BurroughsRiflesRenderer extends EntityRenderer<BurroughsRifles> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "burroughs_rifles"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/burroughs_rifles.png");
    /** Where the threads are tied on the player: this far above the feet and this far behind the body (blocks). */
    public static final double CASE_HEIGHT = 1.65;
    public static final double CASE_BACK = 0.4;

    private final ModelPart body;
    private final ModelPart caseModel;

    public BurroughsRiflesRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.body = ctx.bakeLayer(LAYER);
        this.caseModel = ctx.bakeLayer(BurroughsCaseLayer.LAYER).getChild("case");
        this.shadowRadius = 0.0F;
    }

    public static LayerDefinition definition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        for (int i = 0; i < BurroughsRifles.RIFLES; i++) {
            float x = (float) ((i - (BurroughsRifles.RIFLES - 1) / 2.0) * BurroughsRifles.SPREAD * 16.0);
            PartDefinition gun = r.addOrReplaceChild("rifle" + i, CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 8.0F)          // receiver
                    .addBox(-0.5F, -0.5F, -14.0F, 1.0F, 1.0F, 10.0F)         // barrel
                    .addBox(-0.5F, -3.0F, -3.0F, 1.0F, 1.5F, 5.0F)           // scope
                    .addBox(-0.5F, 1.5F, -2.0F, 1.0F, 4.0F, 2.0F),           // magazine
                    PartPose.offset(x, 8.0F, 0.0F));
            gun.addOrReplaceChild("stock", CubeListBuilder.create().texOffs(32, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 3.0F, 8.0F),
                    PartPose.offset(0.0F, 0.5F, 4.0F));
        }
        // one pixel long, stretched to the length of each thread when drawn
        r.addOrReplaceChild("thread", CubeListBuilder.create().texOffs(61, 29).addBox(-0.25F, -0.25F, 0.0F, 0.5F, 0.5F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static float bob(float age, int i) {
        return Mth.sin(age * 0.12F + i * 1.05F) * 1.8F; // pixels
    }

    @Override
    public void render(BurroughsRifles e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float age = e.tickCount + partial;
        float bodyRot = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        var vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        // the threads, in world axes from the rack to the case on the owner's back
        Entity owner = e.getOwnerEntityId() < 0 ? null : e.level().getEntity(e.getOwnerEntityId());
        double ex = Mth.lerp(partial, e.xo, e.getX());
        double ey = Mth.lerp(partial, e.yo, e.getY());
        double ez = Mth.lerp(partial, e.zo, e.getZ());
        boolean down = e.isCaseDown();
        if (down || owner instanceof LivingEntity) {
            double ax;
            double ay;
            double az;
            if (down) { // the case stands on the floor where it was set down: the threads stay tied to it
                ax = e.getCaseX() - ex;
                ay = e.getCaseY() + CASE_HEIGHT - ey;
                az = e.getCaseZ() - ez;
                ps.pushPose();
                ps.translate(ax, e.getCaseY() - ey, az);
                ps.mulPose(Axis.YP.rotationDegrees(180.0F - e.getCaseYaw()));
                ps.scale(-BurroughsCaseLayer.SCALE, -BurroughsCaseLayer.SCALE, BurroughsCaseLayer.SCALE);
                ps.translate(0.0F, -24.0F / 16.0F, -4.0F / 16.0F);
                caseModel.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(BurroughsCaseLayer.TEXTURE_LOCATION)), light, OverlayTexture.NO_OVERLAY);
                ps.popPose();
            } else {
                LivingEntity o = (LivingEntity) owner;
                float ob = Mth.rotLerp(partial, o.yBodyRotO, o.yBodyRot) * Mth.DEG_TO_RAD;
                ax = Mth.lerp(partial, o.xo, o.getX()) + Mth.sin(ob) * CASE_BACK - ex;
                ay = Mth.lerp(partial, o.yo, o.getY()) + CASE_HEIGHT - ey;
                az = Mth.lerp(partial, o.zo, o.getZ()) - Mth.cos(ob) * CASE_BACK - ez;
            }
            ModelPart thread = body.getChild("thread");
            float br = bodyRot * Mth.DEG_TO_RAD;
            for (int i = 0; i < BurroughsRifles.RIFLES; i++) {
                double xb = (i - (BurroughsRifles.RIFLES - 1) / 2.0) * BurroughsRifles.SPREAD;
                double sx = xb * Mth.cos(br);
                double sy = 0.5 - bob(age, i) / 16.0;
                double sz = xb * Mth.sin(br);
                double dx = ax - sx;
                double dy = ay - sy;
                double dz = az - sz;
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len < 0.05) continue;
                ps.pushPose();
                ps.translate(sx, sy, sz);
                ps.mulPose(Axis.YP.rotation((float) Mth.atan2(dx, dz)));
                ps.mulPose(Axis.XP.rotation((float) -Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
                ps.scale(1.0F, 1.0F, (float) (len * 16.0));
                thread.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
                ps.popPose();
            }
        }

        ps.pushPose();
        ps.translate(0.0F, 0.1F, 0.0F);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        ps.translate(0.0F, 0.4F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        ps.scale(-1.0F, -1.0F, 1.0F);
        ps.translate(0.0F, -0.5F, 0.0F);
        for (int i = 0; i < BurroughsRifles.RIFLES; i++) {
            ModelPart gun = body.getChild("rifle" + i);
            gun.y = 8.0F + bob(age, i);
            gun.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BurroughsRifles e) {
        return TEXTURE;
    }
}
