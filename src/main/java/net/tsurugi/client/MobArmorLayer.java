package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** The full Tsurugi armour (Type 88, Shinkai's dark gold or Masamune's dark blue) drawn on a humanoid mob. */
public class MobArmorLayer<T extends Mob> extends RenderLayer<T, HumanoidModel<T>> {
    private final HumanoidModel<T> outer;
    private final HumanoidModel<T> inner;
    private final ResourceLocation texOuter;
    private final ResourceLocation texInner;
    private final ShinkaiCrest crest;
    private final boolean shinkai;
    /** Masamune the blacksmith shows his face (and the skin he was given) under the armour. */
    private final boolean bareHead;

    public MobArmorLayer(RenderLayerParent<T, HumanoidModel<T>> parent, EntityModelSet models, int variant) {
        super(parent);
        this.outer = new HumanoidModel<>(models.bakeLayer(TsurugiArmorLayer.OUTER_TIGHT));
        this.inner = new HumanoidModel<>(models.bakeLayer(TsurugiArmorLayer.INNER_TIGHT));
        this.texOuter = TsurugiArmorLayer.outer(variant);
        this.texInner = TsurugiArmorLayer.inner(variant);
        this.shinkai = variant == 1;
        this.bareHead = variant == 2;
        this.crest = variant == 1 ? new ShinkaiCrest(models) : null;
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, T mob, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (mob.isInvisible()) return;
        getParentModel().copyPropertiesTo(outer);
        getParentModel().copyPropertiesTo(inner);
        int ov = OverlayTexture.NO_OVERLAY;
        VertexConsumer vo = buffers.getBuffer(RenderType.armorCutoutNoCull(texOuter));
        VertexConsumer vi = buffers.getBuffer(RenderType.armorCutoutNoCull(texInner));
        outer.body.render(ps, vo, light, ov);
        outer.rightArm.render(ps, vo, light, ov);
        outer.leftArm.render(ps, vo, light, ov);
        outer.rightLeg.render(ps, vo, light, ov);
        outer.leftLeg.render(ps, vo, light, ov);
        inner.rightLeg.render(ps, vi, light, ov);
        inner.leftLeg.render(ps, vi, light, ov);
        if (bareHead) return;
        VertexConsumer vh = buffers.getBuffer(RenderType.armorCutoutNoCull(texOuter));
        outer.head.render(ps, vh, light, ov);
        outer.hat.render(ps, vh, light, ov);
        if (shinkai) crest.render(outer.head, ps, buffers, light);
    }
}
