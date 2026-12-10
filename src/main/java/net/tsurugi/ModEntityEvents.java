package net.tsurugi;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.tsurugi.entity.EnemyTsurugi;
import net.tsurugi.entity.RokuharaSoldier;
import net.tsurugi.entity.ShinkaiBlacksmith;

@EventBusSubscriber(modid = TsurugiMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntityEvents {
    private ModEntityEvents() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.SOLDIER.get(), RokuharaSoldier.attributes().build());
        e.put(ModEntities.ENEMY.get(), EnemyTsurugi.attributes().build());
        e.put(ModEntities.BLACKSMITH.get(), ShinkaiBlacksmith.attributes().build());
        e.put(ModEntities.MASAMUNE_STUDENT.get(), net.tsurugi.entity.MasamuneStudent.attributes().build());
        e.put(ModEntities.MASAMUNE.get(), net.tsurugi.entity.MasamuneBlacksmith.attributes().build());
        e.put(ModEntities.SHINKAI.get(), net.tsurugi.entity.ShinkaiCentipede.attributes().build());
        e.put(ModEntities.GUTS_ROPE.get(), net.tsurugi.entity.GutsRope.attributes().build());
        e.put(ModEntities.MASAMUNE_SCORPION.get(), net.tsurugi.entity.MasamuneScorpion.attributes().build());
        e.put(ModEntities.GHQ_MUSHA.get(), net.tsurugi.entity.GhqMusha.attributes().build());
        e.put(ModEntities.BURROUGHS_RIFLES.get(), net.tsurugi.entity.BurroughsRifles.attributes().build());
        e.put(ModEntities.SHINKAI_SEGMENT.get(), net.tsurugi.entity.ShinkaiSegment.attributes().build());
    }
}
