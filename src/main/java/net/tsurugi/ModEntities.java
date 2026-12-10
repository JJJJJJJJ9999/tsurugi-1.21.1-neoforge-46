package net.tsurugi;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.tsurugi.entity.EnemyTsurugi;
import net.tsurugi.entity.RokuharaSoldier;
import net.tsurugi.entity.MasamuneBlacksmith;
import net.tsurugi.entity.GutsRope;
import net.tsurugi.entity.MasamuneScorpion;
import net.tsurugi.entity.MasamuneStudent;
import net.tsurugi.entity.ShinkaiBlacksmith;
import net.tsurugi.entity.ShinkaiCentipede;
import net.tsurugi.entity.ShinkaiSegment;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, TsurugiMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<RokuharaSoldier>> SOLDIER = ENTITIES.register("rokuhara_soldier",
            () -> EntityType.Builder.of(RokuharaSoldier::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(10).build("rokuhara_soldier"));
    public static final DeferredHolder<EntityType<?>, EntityType<EnemyTsurugi>> ENEMY = ENTITIES.register("enemy_tsurugi",
            () -> EntityType.Builder.of(EnemyTsurugi::new, MobCategory.MONSTER).sized(0.72F, 2.34F).clientTrackingRange(12).build("enemy_tsurugi"));
    public static final DeferredHolder<EntityType<?>, EntityType<ShinkaiBlacksmith>> BLACKSMITH = ENTITIES.register("shinkai_blacksmith",
            () -> EntityType.Builder.of(ShinkaiBlacksmith::new, MobCategory.MONSTER).sized(0.7F, 2.1F).clientTrackingRange(10).build("shinkai_blacksmith"));

    public static final DeferredHolder<EntityType<?>, EntityType<ShinkaiCentipede>> SHINKAI = ENTITIES.register("shinkai",
            () -> EntityType.Builder.of(ShinkaiCentipede::new, MobCategory.MISC).sized(7.0F, 7.0F).clientTrackingRange(16).updateInterval(1).fireImmune().build("shinkai"));
    public static final DeferredHolder<EntityType<?>, EntityType<ShinkaiSegment>> SHINKAI_SEGMENT = ENTITIES.register("shinkai_segment",
            () -> EntityType.Builder.of(ShinkaiSegment::new, MobCategory.MISC).sized(7.0F, 7.0F).clientTrackingRange(16).updateInterval(1).fireImmune().build("shinkai_segment"));

    public static final DeferredHolder<EntityType<?>, EntityType<MasamuneStudent>> MASAMUNE_STUDENT = ENTITIES.register("masamune_student",
            () -> EntityType.Builder.of(MasamuneStudent::new, MobCategory.MONSTER).sized(0.72F, 2.34F).clientTrackingRange(12).build("masamune_student"));
    public static final DeferredHolder<EntityType<?>, EntityType<MasamuneBlacksmith>> MASAMUNE = ENTITIES.register("masamune",
            () -> EntityType.Builder.of(MasamuneBlacksmith::new, MobCategory.MONSTER).sized(0.72F, 2.34F).clientTrackingRange(12).build("masamune"));

    public static final DeferredHolder<EntityType<?>, EntityType<MasamuneScorpion>> MASAMUNE_SCORPION = ENTITIES.register("masamune_scorpion",
            () -> EntityType.Builder.of(MasamuneScorpion::new, MobCategory.MISC).sized(2.4F, 1.6F).clientTrackingRange(12).updateInterval(2).fireImmune().build("masamune_scorpion"));

    public static final DeferredHolder<EntityType<?>, EntityType<GutsRope>> GUTS_ROPE = ENTITIES.register("guts_rope",
            () -> EntityType.Builder.of(GutsRope::new, MobCategory.MISC).sized(1.6F, 2.4F).clientTrackingRange(12).updateInterval(1).fireImmune().build("guts_rope"));

    public static final DeferredHolder<EntityType<?>, EntityType<net.tsurugi.entity.BurroughsRifles>> BURROUGHS_RIFLES = ENTITIES.register("burroughs_rifles",
            () -> EntityType.Builder.of(net.tsurugi.entity.BurroughsRifles::new, MobCategory.MISC).sized(1.2F, 0.8F).clientTrackingRange(12).updateInterval(1).fireImmune().build("burroughs_rifles"));

    public static final DeferredHolder<EntityType<?>, EntityType<net.tsurugi.entity.GhqMusha>> GHQ_MUSHA = ENTITIES.register("ghq_musha",
            () -> EntityType.Builder.of(net.tsurugi.entity.GhqMusha::new, MobCategory.MONSTER).sized(0.72F, 2.34F).clientTrackingRange(12).build("ghq_musha"));

    public static final DeferredHolder<EntityType<?>, EntityType<net.tsurugi.entity.BurroughsBolt>> BURROUGHS_BOLT = ENTITIES.register("burroughs_bolt",
            () -> EntityType.Builder.<net.tsurugi.entity.BurroughsBolt>of(net.tsurugi.entity.BurroughsBolt::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(16).updateInterval(1).fireImmune().build("burroughs_bolt"));

    private ModEntities() {}
}
