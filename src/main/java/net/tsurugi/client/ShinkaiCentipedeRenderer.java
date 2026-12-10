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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.tsurugi.TsurugiMod;

/**
 * Shinkai's centipede form. One renderer for the head and for the pieces behind it. The models are small (1 pixel
 * = half a block, see SCALE) so the 128 x 64 skin stays sharp: a piece is 5 x 5 x 7 blocks of body plus legs out to
 * 7 blocks wide, the head 6 x 6 x 6 with mandibles and antennae.
 */
public class ShinkaiCentipedeRenderer<T extends Mob> extends EntityRenderer<T> {
    public static final ModelLayerLocation HEAD_LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "shinkai_head"), "main");
    public static final ModelLayerLocation SEGMENT_LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "shinkai_segment"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/shinkai_centipede.png");
    /** Model pixels to blocks: 8 / 16 = half a block per pixel. */
    private static final float SCALE = 8.0F;

    private final ModelPart root;
    private final boolean head;

    public ShinkaiCentipedeRenderer(EntityRendererProvider.Context ctx, boolean head) {
        super(ctx);
        this.head = head;
        this.root = ctx.bakeLayer(head ? HEAD_LAYER : SEGMENT_LAYER);
        this.shadowRadius = 0.0F;
    }

    public static LayerDefinition headDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 26).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F), PartPose.ZERO);
        r.addOrReplaceChild("mand_r", CubeListBuilder.create().texOffs(50, 14).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 8.0F),
                PartPose.offset(-3.0F, 3.0F, -6.0F));
        r.addOrReplaceChild("mand_l", CubeListBuilder.create().texOffs(50, 14).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 8.0F),
                PartPose.offset(3.0F, 3.0F, -6.0F));
        r.addOrReplaceChild("ant_r", CubeListBuilder.create().texOffs(60, 26).addBox(-0.5F, -0.5F, -10.0F, 1.0F, 1.0F, 10.0F),
                PartPose.offsetAndRotation(-3.0F, -6.0F, -5.0F, -0.45F, 0.0F, 0.0F));
        r.addOrReplaceChild("ant_l", CubeListBuilder.create().texOffs(60, 26).addBox(-0.5F, -0.5F, -10.0F, 1.0F, 1.0F, 10.0F),
                PartPose.offsetAndRotation(3.0F, -6.0F, -5.0F, -0.45F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition segmentDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -5.0F, -7.0F, 10.0F, 10.0F, 14.0F), PartPose.ZERO);
        r.addOrReplaceChild("spine", CubeListBuilder.create().texOffs(50, 0).addBox(-2.0F, -7.0F, -5.0F, 4.0F, 2.0F, 10.0F), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? 5.0F : -7.0F;
            float z = i < 2 ? -3.5F : 3.5F;
            r.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(50, 26).addBox(0.0F, -3.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                    PartPose.offset(x, 0.0F, z));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(T e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float age = e.tickCount + partial;
        if (head) {
            float bite = e.getAttackAnim(partial); // 0..1 while it thrashes
            float open = 0.15F + 0.9F * Mth.sin(bite * Mth.PI);
            root.getChild("mand_r").yRot = open;
            root.getChild("mand_l").yRot = -open;
            float sway = Mth.sin(age * 0.2F) * 0.06F;
            root.getChild("ant_r").yRot = sway;
            root.getChild("ant_l").yRot = -sway;
        } else {
            for (int i = 0; i < 4; i++) {
                root.getChild("leg" + i).xRot = Mth.sin(age * 0.5F + e.getId() * 0.9F + i * 1.6F) * 0.45F;
            }
        }
        ps.pushPose();
        ps.translate(0.0, 3.5, 0.0); // the box is 7 high; the model is drawn around its middle
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        ps.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        ps.scale(-SCALE, -SCALE, SCALE);
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        root.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return TEXTURE;
    }
}
