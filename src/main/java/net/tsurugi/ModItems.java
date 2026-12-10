package net.tsurugi;

import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.tsurugi.item.TsurugiArmorItem;
import net.tsurugi.item.TsurugiBladeItem;
import net.tsurugi.item.TsurugiBriefcaseItem;
import net.tsurugi.item.UnassignedBriefcaseItem;
import net.tsurugi.item.VesselItem;

public final class ModItems {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, TsurugiMod.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TsurugiMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TsurugiMod.MOD_ID);

    /** Unbreakable (no durability), very high defense / toughness / knockback resistance. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> TSURUGI_MATERIAL =
            ARMOR_MATERIALS.register("tsurugi", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                        m.put(ArmorItem.Type.HELMET, 4);
                        m.put(ArmorItem.Type.CHESTPLATE, 9);
                        m.put(ArmorItem.Type.LEGGINGS, 7);
                        m.put(ArmorItem.Type.BOOTS, 4);
                    }),
                    0,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.EMPTY,
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, "tsurugi"))),
                    4.0F,
                    0.2F));

    private static Item.Properties props() {
        return new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC);
    }

    /** Crafting component only. */
    public static final DeferredItem<Item> CORE =
            ITEMS.register("tsurugi_core", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    /** The usable item: sensors + calls the mass-produced Tsurugi. */
    public static final DeferredItem<Item> BRIEFCASE =
            ITEMS.register("tsurugi_briefcase", () -> new TsurugiBriefcaseItem(props()));
    /** Craftable. Becomes the assigned briefcase when used on a vessel with a soul in it. */
    public static final DeferredItem<Item> BRIEFCASE_UNASSIGNED = ITEMS.register("tsurugi_briefcase_unassigned",
            () -> new UnassignedBriefcaseItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> BLADE =
            ITEMS.register("tsurugi_blade", () -> new TsurugiBladeItem(props().attributes(TsurugiBladeItem.createAttributes())));
    /** What the blade becomes with the Shinkai Tsurugi: same thing, other name and texture. */
    public static final DeferredItem<Item> SHINKAI_BLADE =
            ITEMS.register("tsurugi_blade_shinkai", () -> new TsurugiBladeItem(props().attributes(TsurugiBladeItem.createAttributes(true))));
    /** What the blade becomes with the Masamune Tsurugi: a long odachi. */
    public static final DeferredItem<Item> MASAMUNE_BLADE =
            ITEMS.register("tsurugi_blade_masamune", () -> new TsurugiBladeItem(props().attributes(TsurugiBladeItem.createMasamune())));
    public static final DeferredItem<Item> HELMET = ITEMS.register("tsurugi_helmet",
            () -> new TsurugiArmorItem(TSURUGI_MATERIAL, ArmorItem.Type.HELMET, props()));
    public static final DeferredItem<Item> CHESTPLATE = ITEMS.register("tsurugi_chestplate",
            () -> new TsurugiArmorItem(TSURUGI_MATERIAL, ArmorItem.Type.CHESTPLATE, props()));
    public static final DeferredItem<Item> LEGGINGS = ITEMS.register("tsurugi_leggings",
            () -> new TsurugiArmorItem(TSURUGI_MATERIAL, ArmorItem.Type.LEGGINGS, props()));
    public static final DeferredItem<Item> BOOTS = ITEMS.register("tsurugi_boots",
            () -> new TsurugiArmorItem(TSURUGI_MATERIAL, ArmorItem.Type.BOOTS, props()));

    /** Crafted from a core + a full iron armour set. Right-click a villager to arm it. */
    public static final DeferredItem<Item> VESSEL = ITEMS.register("tsurugi_vessel",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), false));
    /** The same vessel with a soul inside it. Place it and right-click with a briefcase. */
    public static final DeferredItem<Item> SOUL_VESSEL = ITEMS.register("tsurugi_vessel_soul",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE), true));

    private static Item.Properties artifactProps() {
        return new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE);
    }

    /** Shinkai's five artifacts: crafting items only, whatever their names say. */
    public static final DeferredItem<Item> SHINKAI_HELMET = ITEMS.register("shinkai_helmet", () -> new net.tsurugi.item.ArtifactItem(artifactProps()));
    public static final DeferredItem<Item> SHINKAI_CHESTPLATE = ITEMS.register("shinkai_chestplate", () -> new net.tsurugi.item.ArtifactItem(artifactProps()));
    public static final DeferredItem<Item> SHINKAI_LEGGINGS = ITEMS.register("shinkai_leggings", () -> new net.tsurugi.item.ArtifactItem(artifactProps()));
    public static final DeferredItem<Item> SHINKAI_BOOTS = ITEMS.register("shinkai_boots", () -> new net.tsurugi.item.ArtifactItem(artifactProps()));
    public static final DeferredItem<Item> SHINKAI_KATANA = ITEMS.register("shinkai_katana", () -> new net.tsurugi.item.ArtifactItem(artifactProps()));
    /** A Tsurugi vessel + the five artifacts. Arms a villager with the yellow Shinkai Tsurugi. */
    public static final DeferredItem<Item> VESSEL_SHINKAI = ITEMS.register("tsurugi_vessel_shinkai",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(16).rarity(Rarity.RARE), false, true));
    public static final DeferredItem<Item> SOUL_VESSEL_SHINKAI = ITEMS.register("tsurugi_vessel_soul_shinkai",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), true, true));
    /** Masamune's five artifacts: crafting items only. */
    public static final DeferredItem<Item> MASAMUNE_HELMET = ITEMS.register("masamune_helmet", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.masamune"));
    public static final DeferredItem<Item> MASAMUNE_CHESTPLATE = ITEMS.register("masamune_chestplate", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.masamune"));
    public static final DeferredItem<Item> MASAMUNE_LEGGINGS = ITEMS.register("masamune_leggings", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.masamune"));
    public static final DeferredItem<Item> MASAMUNE_BOOTS = ITEMS.register("masamune_boots", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.masamune"));
    public static final DeferredItem<Item> MASAMUNE_ODACHI = ITEMS.register("masamune_odachi", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.masamune"));
    /** A Tsurugi vessel + the five Masamune artifacts. Arms a villager with the dark blue Masamune Tsurugi. It cannot be placed. */
    public static final DeferredItem<Item> VESSEL_MASAMUNE = ITEMS.register("tsurugi_vessel_masamune",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(16).rarity(Rarity.RARE), false, false, true));
    public static final DeferredItem<Item> SOUL_VESSEL_MASAMUNE = ITEMS.register("tsurugi_vessel_soul_masamune",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), true, false, true));
    /** William Burroughs's five artifacts: the armour set and the wristblade, crafting items only. */
    public static final DeferredItem<Item> BURROUGHS_HELMET = ITEMS.register("burroughs_helmet", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.burroughs"));
    public static final DeferredItem<Item> BURROUGHS_CHESTPLATE = ITEMS.register("burroughs_chestplate", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.burroughs"));
    public static final DeferredItem<Item> BURROUGHS_LEGGINGS = ITEMS.register("burroughs_leggings", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.burroughs"));
    public static final DeferredItem<Item> BURROUGHS_BOOTS = ITEMS.register("burroughs_boots", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.burroughs"));
    public static final DeferredItem<Item> BURROUGHS_WRISTBLADE = ITEMS.register("burroughs_wristblade", () -> new net.tsurugi.item.ArtifactItem(artifactProps(), "tooltip.tsurugi.artifact.burroughs"));
    /** A Tsurugi vessel + the five Burroughs artifacts. Arms a villager with the silver Burroughs Tsurugi. It cannot be placed. */
    public static final DeferredItem<Item> VESSEL_BURROUGHS = ITEMS.register("tsurugi_vessel_burroughs",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(16).rarity(Rarity.RARE), false, false, false, true));
    public static final DeferredItem<Item> SOUL_VESSEL_BURROUGHS = ITEMS.register("tsurugi_vessel_soul_burroughs",
            () -> new VesselItem(ModBlocks.VESSEL.get(), new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), true, false, false, true));
    /** Craftable. Becomes William Burroughs's violin case when used on her vessel with a soul in it (a briefcase is refused there). */
    public static final DeferredItem<Item> VIOLIN_CASE_UNASSIGNED = ITEMS.register("violin_case_unassigned",
            () -> new net.tsurugi.item.UnassignedViolinCaseItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** The assigned violin case: it does what the briefcase does, for her Tsurugi. */
    public static final DeferredItem<Item> VIOLIN_CASE = ITEMS.register("violin_case", () -> new TsurugiBriefcaseItem(props()));
    public static final DeferredItem<Item> BURROUGHS_BLADE = ITEMS.register("tsurugi_blade_burroughs", () -> new TsurugiBladeItem(props().attributes(TsurugiBladeItem.createBurroughs())));
    public static final DeferredItem<Item> BURROUGHS_CROSSBOW = ITEMS.register("burroughs_crossbow",
            () -> new net.tsurugi.item.BurroughsCrossbowItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    /** 4 paper. Chooses speed / strength / defense. */
    public static final DeferredItem<Item> SCHEMATIC = ITEMS.register("schematic",
            () -> new net.tsurugi.item.SchematicItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    /** What the Rokuhara soldiers carry. */
    public static final DeferredItem<Item> RIFLE = ITEMS.register("rokuhara_rifle", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("tsurugi",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tsurugi"))
                    .icon(() -> new ItemStack(BRIEFCASE.get()))
                    .displayItems((params, out) -> {
                        out.accept(BRIEFCASE_UNASSIGNED.get());
                        out.accept(BRIEFCASE.get());
                        out.accept(CORE.get());
                        out.accept(VESSEL.get());
                        out.accept(SOUL_VESSEL.get());
                        out.accept(SCHEMATIC.get());
                        out.accept(SHINKAI_HELMET.get());
                        out.accept(SHINKAI_CHESTPLATE.get());
                        out.accept(SHINKAI_LEGGINGS.get());
                        out.accept(SHINKAI_BOOTS.get());
                        out.accept(SHINKAI_KATANA.get());
                        out.accept(VESSEL_SHINKAI.get());
                        out.accept(SOUL_VESSEL_SHINKAI.get());
                        out.accept(MASAMUNE_HELMET.get());
                        out.accept(MASAMUNE_CHESTPLATE.get());
                        out.accept(MASAMUNE_LEGGINGS.get());
                        out.accept(MASAMUNE_BOOTS.get());
                        out.accept(MASAMUNE_ODACHI.get());
                        out.accept(VESSEL_MASAMUNE.get());
                        out.accept(SOUL_VESSEL_MASAMUNE.get());
                        out.accept(BURROUGHS_HELMET.get());
                        out.accept(BURROUGHS_CHESTPLATE.get());
                        out.accept(BURROUGHS_LEGGINGS.get());
                        out.accept(BURROUGHS_BOOTS.get());
                        out.accept(BURROUGHS_WRISTBLADE.get());
                        out.accept(VESSEL_BURROUGHS.get());
                        out.accept(SOUL_VESSEL_BURROUGHS.get());
                        out.accept(VIOLIN_CASE_UNASSIGNED.get());
                        out.accept(VIOLIN_CASE.get());
                        out.accept(RIFLE.get());
                    })
                    .build());

    private ModItems() {}
}
