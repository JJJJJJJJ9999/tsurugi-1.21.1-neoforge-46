package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.tsurugi.TsurugiMod;

/**
 * The little dark gold mechanical centipede crawling over the top of Shinkai's helmet (front to back), drawn on the
 * head of every Shinkai Tsurugi: the player's, a villager's, the blacksmith's.
 */
public final class ShinkaiCrest {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "shinkai_crest"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/shinkai_crest.png");

    private final ModelPart root;

    public ShinkaiCrest(EntityModelSet models) {
        this.root = models.bakeLayer(LAYER);
    }

    public static LayerDefinition definition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        // the body: five arched segments over the top of the helmet (its top is at y = -9 with the armour's growth)
        float[] arch = {-10.6F, -11.4F, -11.9F, -11.4F, -10.6F};
        for (int i = 0; i < 5; i++) {
            float z = -4.0F + i * 2.0F;
            r.addOrReplaceChild("seg" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, arch[i], z, 5.0F, 2.0F, 2.0F), PartPose.ZERO);
            r.addOrReplaceChild("legl" + i, CubeListBuilder.create().texOffs(16, 0).addBox(2.5F, arch[i] + 1.0F, z + 0.5F, 1.5F, 1.5F, 1.0F), PartPose.ZERO);
            r.addOrReplaceChild("legr" + i, CubeListBuilder.create().texOffs(16, 0).addBox(-4.0F, arch[i] + 1.0F, z + 0.5F, 1.5F, 1.5F, 1.0F), PartPose.ZERO);
        }
        // the tail hangs down the back of the helmet
        r.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(16, 0).addBox(-1.0F, -10.6F, 6.0F, 2.0F, 4.0F, 1.5F), PartPose.ZERO);
        // the head at the front, with eyes, mandibles and antennae
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 8).addBox(-2.0F, -11.0F, -8.0F, 4.0F, 3.0F, 4.0F), PartPose.ZERO);
        r.addOrReplaceChild("mand_l", CubeListBuilder.create().texOffs(16, 0).addBox(0.6F, -9.0F, -9.5F, 1.0F, 1.0F, 2.0F), PartPose.ZERO);
        r.addOrReplaceChild("mand_r", CubeListBuilder.create().texOffs(16, 0).addBox(-1.6F, -9.0F, -9.5F, 1.0F, 1.0F, 2.0F), PartPose.ZERO);
        r.addOrReplaceChild("ant_l", CubeListBuilder.create().texOffs(16, 0).addBox(0.6F, -0.5F, -3.0F, 0.8F, 0.8F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -11.0F, -7.5F, -0.6F, 0.35F, 0.0F));
        r.addOrReplaceChild("ant_r", CubeListBuilder.create().texOffs(16, 0).addBox(-1.4F, -0.5F, -3.0F, 0.8F, 0.8F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -11.0F, -7.5F, -0.6F, -0.35F, 0.0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    /** Draws the centipede in the pose of {@code head}, a model part of an already posed armour model. */
    public void render(ModelPart head, PoseStack ps, MultiBufferSource buffers, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        ps.pushPose();
        head.translateAndRotate(ps);
        root.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
}
