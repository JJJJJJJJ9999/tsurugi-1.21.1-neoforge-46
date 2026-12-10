package net.tsurugi.suit;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.tsurugi.ModItems;

/**
 * The variant (normal / shinkai) and the stat focus (none / speed / strength / defense) of the player's Tsurugi.
 * Both live in one number on the briefcase: kind = stat * 2 + (shinkai ? 1 : 0). It is copied from the schematic
 * in a villager's slot to the soul vessel, from the vessel block to the briefcase.
 */
public final class Stat {
    public static final String KIND = "TsurugiKind";
    public static final String STAT = "TsurugiStat";
    public static final int NONE = 0;
    public static final int SPEED = 1;
    public static final int STRENGTH = 2;
    public static final int DEFENSE = 3;
    /** Normal top speed in blocks per tick (50 blocks per second). */
    public static final double BASE_SPEED = 2.5;

    private Stat() {}

    public static int make(int stat, boolean shinkai) {
        return stat * 2 + (shinkai ? 1 : 0);
    }

    /** The Masamune Tsurugi is a flag on top of the old numbering, so briefcases made before it keep their meaning. */
    public static final int MASAMUNE_BIT = 8;

    /** William Burroughs's Tsurugi is another flag on top of that numbering (it needs the 5th bit; the vessel block holds 0..31). */
    public static final int BURROUGHS_BIT = 16;
    /** Her top speed: 60 blocks per second. */
    public static final double BURROUGHS_SPEED = 3.0;

    public static boolean burroughsOf(int kind) {
        return (kind & BURROUGHS_BIT) != 0;
    }

    public static int statOf(int kind) {
        return (kind & 7) >> 1;
    }

    public static boolean masamuneOf(int kind) {
        return (kind & MASAMUNE_BIT) != 0;
    }

    /** 0 normal Type 88, 1 Shinkai, 2 Masamune, 3 Burroughs. */
    public static int variantOf(int kind) {
        return burroughsOf(kind) ? 3 : masamuneOf(kind) ? 2 : shinkaiOf(kind) ? 1 : 0;
    }

    /** Stat and variant (0 / 1 / 2) as one kind number. */
    public static int make(int stat, int variant) {
        return stat * 2 + (variant == 1 ? 1 : 0) + (variant == 2 ? MASAMUNE_BIT : 0) + (variant == 3 ? BURROUGHS_BIT : 0);
    }

    public static boolean shinkaiOf(int kind) {
        return (kind & 1) != 0 && !masamuneOf(kind) && !burroughsOf(kind);
    }

    /** Carries a briefcase made for a Shinkai tsurugi: he may call Shinkai in his centipede form. */
    public static boolean ownsShinkai(Player p) {
        return TsurugiSuit.hasBriefcase(p) && shinkaiOf(kind(p));
    }

    /** Carries a briefcase made for the Masamune tsurugi: he may call Masamune in his scorpion form. */
    public static boolean ownsMasamune(Player p) {
        return TsurugiSuit.hasBriefcase(p) && masamuneOf(kind(p));
    }

    /** Carries the violin case made for William Burroughs's Tsurugi: she may call her rifles. */
    public static boolean ownsBurroughs(Player p) {
        return TsurugiSuit.hasBriefcase(p) && burroughsOf(kind(p));
    }

    /** The kind written on the first briefcase (or violin case) the player carries (0 when none). */
    public static int kind(Player p) {
        for (ItemStack s : p.getInventory().items) {
            if (TsurugiSuit.isCase(s)) return ItemData.get(s, KIND);
        }
        for (ItemStack s : p.getInventory().offhand) {
            if (TsurugiSuit.isCase(s)) return ItemData.get(s, KIND);
        }
        return 0;
    }

    /** Server: off the briefcase. Clients: off the synced marker modifiers, so other players' stats are known too. */
    public static int stat(Player p) {
        if (!TsurugiSuit.isPiloting(p)) return NONE;
        if (p instanceof net.minecraft.server.level.ServerPlayer) return statOf(kind(p));
        return TsurugiSuit.syncedStat(p);
    }

    /**
     * Top speed in blocks per tick. The schematic adds to the base 50 blocks/s: speed +5 b/s, strength -5 b/s.
     * Everything that depends on "full speed" (flight cap, chase speed, damage scaling) reads this.
     */
    public static double maxSpeed(Player p) {
        return (TsurugiSuit.isBurroughs(p) ? BURROUGHS_SPEED : BASE_SPEED) + switch (stat(p)) {
            case SPEED -> 0.25;
            case STRENGTH -> -0.25;
            default -> 0.0;
        };
    }

    /** Added to every blade attack: strength +10, defense -10. */
    public static float bladeDelta(Player p) {
        return switch (stat(p)) {
            case STRENGTH -> 10.0F;
            case DEFENSE -> -10.0F;
            default -> 0.0F;
        };
    }

    /**
     * The Tsurugi defense on top of real armour. The Shinkai base is 1.5x the normal one (36 vs 24), Masamune's 2x (48); the
     * schematic adds to whichever base it is: speed -20 %, defense +50 %.
     */
    public static double armor(int stat, int variant) {
        double base = TsurugiSuit.ARMOR_BONUS * (variant == 2 ? 2.0 : variant == 1 ? 1.5 : 1.0);
        return base + base * switch (stat) {
            case SPEED -> -0.2;
            case DEFENSE -> 0.5;
            default -> 0.0;
        };
    }
}
