package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Wings on the waist, booster pods and spinning propellers on the back of a Rokuhara Musha or of Shinkai. */
public class MobBoosterLayer<T extends Mob> extends RenderLayer<T, HumanoidModel<T>> {
    private final ModelPart body;
    private final ResourceLocation texture;

    public MobBoosterLayer(RenderLayerParent<T, HumanoidModel<T>> parent, ModelPart root, ResourceLocation texture) {
        super(parent);
        this.body = root.getChild("body_group");
        this.texture = texture;
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, T mob, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (mob.isInvisible()) return;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        float spin = ageInTicks * (mob.getDeltaMovement().lengthSqr() > 0.2 ? 1.6F : 0.25F);
        for (int i = 0; i < BoosterLayer.PROPS.length; i++) {
            body.getChild(BoosterLayer.PROPS[i]).zRot = (i % 2 == 0 ? spin : -spin);
        }
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        body.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
}
