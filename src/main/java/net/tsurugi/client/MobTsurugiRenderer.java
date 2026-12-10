package net.tsurugi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.tsurugi.TsurugiMod;

/** One renderer for the three humanoid mobs: skin, optional Tsurugi armour layer, size, rifle pose. */
public class MobTsurugiRenderer<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
    private final ResourceLocation texture;
    private final float size;
    private final boolean rifle;

    /** armour: 0 none, 1 Type 88, 2 Shinkai (dark gold), 3 Masamune (dark blue). */
    public MobTsurugiRenderer(EntityRendererProvider.Context ctx, String tex, float size, int armour, boolean rifle) {
        this(ctx, tex, size, armour, rifle, false);
    }

    /** stances: the dojo fighters hold jodan, chudan or gedan depending on how high they are above their target. */
    public MobTsurugiRenderer(EntityRendererProvider.Context ctx, String tex, float size, int armour, boolean rifle, boolean stances) {
        this(ctx, tex, size, armour, rifle, stances, armour == 2 ? "_shinkai" : armour == 3 ? "_masamune" : "");
    }

    /** boosterSuffix: picks textures/entity/booster{suffix}.png for the wings and pods. */
    public MobTsurugiRenderer(EntityRendererProvider.Context ctx, String tex, float size, int armour, boolean rifle, boolean stances, String boosterSuffix) {
        super(ctx, new JodanModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE), armour > 0, stances), 0.5F);
        this.texture = ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/"+tex+".png");
        this.size = size;
        this.rifle = rifle;
        if (armour > 0) {
            addLayer(new MobArmorLayer<>(this, ctx.getModelSet(), armour - 1));
            addLayer(new MobBoosterLayer<>(this, ctx.bakeLayer(BoosterLayer.MOB_LAYER), ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "textures/entity/booster"+boosterSuffix+".png")));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return texture;
    }

    @Override
    protected void scale(T mob, PoseStack ps, float partial) {
        ps.scale(size, size, size);
    }

    @Override
    public void render(T mob, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
        model.rightArmPose = rifle && mob.isAggressive() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.EMPTY;
        super.render(mob, yaw, partial, ps, buffers, light);
    }

    /** Fliers hold their sword up in jodan (high guard) and trail their legs. */
    private static class JodanModel<M extends Mob> extends HumanoidModel<M> {
        private final boolean jodan;
        private final boolean stances;

        JodanModel(net.minecraft.client.model.geom.ModelPart root, boolean jodan, boolean stances) {
            super(root);
            this.jodan = jodan;
            this.stances = stances;
        }

        @Override
        public void setupAnim(M mob, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
            super.setupAnim(mob, limbSwing, limbSwingAmount, age, yaw, pitch);
            if (!jodan) return;
            // fighting: above the target (looking down at it) is jodan, level chudan, below it (looking up) gedan
            int stance = !stances || !mob.isAggressive() ? 0 : pitch > 12.0F ? 0 : pitch < -12.0F ? 2 : 1;
            if (stance == 1) { // chudan: the blade level in front
                rightArm.xRot = -1.4F;
                rightArm.yRot = -0.15F;
                rightArm.zRot = 0.0F;
                leftArm.xRot = -1.35F;
                leftArm.yRot = 0.4F;
                leftArm.zRot = 0.0F;
                rightLeg.xRot = 0.2F;
                rightLeg.yRot = 0.0F;
                leftLeg.xRot = -0.1F;
                leftLeg.yRot = 0.0F;
                return;
            }
            if (stance == 2) { // gedan: the blade low, pointing down and forward
                rightArm.xRot = -0.6F;
                rightArm.yRot = -0.1F;
                rightArm.zRot = 0.0F;
                leftArm.xRot = -0.55F;
                leftArm.yRot = 0.35F;
                leftArm.zRot = 0.0F;
                rightLeg.xRot = 0.5F;
                rightLeg.yRot = 0.0F;
                leftLeg.xRot = -0.25F;
                leftLeg.yRot = 0.0F;
                return;
            }
            rightArm.xRot = -2.2F;
            rightArm.yRot = -0.05F;
            rightArm.zRot = 0.0F;
            leftArm.xRot = -2.1F;
            leftArm.yRot = 0.45F;
            leftArm.zRot = 0.0F;
            rightLeg.xRot = 0.35F;
            rightLeg.yRot = 0.0F;
            leftLeg.xRot = 0.15F;
            leftLeg.yRot = 0.0F;
        }
    }
}
