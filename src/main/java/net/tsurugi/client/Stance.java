package net.tsurugi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import net.tsurugi.net.Packets;

/** The sword stance picked with the scroll wheel. 0 freestyle, 1 jodan, 2 chudan, 3 gedan. */
public final class Stance {
    public static final int FREESTYLE = 0;
    public static final int JODAN = 1;
    public static final int CHUDAN = 2;
    public static final int GEDAN = 3;
    private static final String[] NAMES = {"freestyle", "jodan", "chudan", "gedan"};
    public static int current = FREESTYLE;
    /** Chudan only: 0 nothing held, 1 left click held (thrust), 2 right click held (side stance). */
    public static int mode = 0;

    private Stance() {}

    public static void select(int id) {
        current = Math.floorMod(id, 4);
        mode = 0;
        send();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("msg.tsurugi.stance." + NAMES[current]), true);
        }
    }

    private static void send() {
        PacketDistributor.sendToServer(new Packets.Stance(current | (mode << 4)));
    }

    /** Chudan hold state changed (left / right click): tell the server and the other players. */
    public static void setMode(int m) {
        if (m == mode) return;
        mode = m;
        send();
    }

    public static void reset() {
        current = FREESTYLE;
        mode = 0;
    }
}
