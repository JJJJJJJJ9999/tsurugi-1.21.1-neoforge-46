package net.tsurugi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.tsurugi.TsurugiMod;
import net.tsurugi.entity.ShinkaiCentipede;
import net.tsurugi.entity.ShinkaiSegment;
import net.tsurugi.net.MoveNet;

/** Middle click on an entity: Shinkai (in his centipede form) is signalled to attack it, peaceful or not. */
@EventBusSubscriber(modid = TsurugiMod.MOD_ID, value = Dist.CLIENT)
public final class ShinkaiClient {
    private static final double RANGE = 200.0;

    private ShinkaiClient() {}

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre e) {
        if (e.getButton() != 2 || e.getAction() != 1) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(RANGE));
        AABB box = mc.player.getBoundingBox().expandTowards(look.scale(RANGE)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.level, mc.player, eye, end, box,
                en -> en instanceof LivingEntity && en != mc.player && !en.isSpectator()
                        && !(en instanceof ShinkaiCentipede) && !(en instanceof ShinkaiSegment)
                        && !(en instanceof net.tsurugi.entity.MasamuneScorpion) && !(en instanceof net.tsurugi.entity.BurroughsRifles), 0.3F);
        MoveNet.signal(hit != null ? hit.getEntity().getId() : -1); // nothing there: stand down
    }
}
