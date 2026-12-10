package net.tsurugi.net;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends the move packets (the one place that differs between the loaders). */
public final class MoveNet {
    private MoveNet() {}

    public static void cooldown(ServerPlayer p, int move, int ticks) {
        PacketDistributor.sendToPlayer(p, new Packets.MoveCd(move, ticks));
    }

    public static void slow(ServerPlayer p, int ticks) {
        PacketDistributor.sendToPlayer(p, new Packets.MoveSlow(ticks));
    }

    public static void lockPos(ServerPlayer p, Packets.LockPos m) {
        PacketDistributor.sendToPlayer(p, m);
    }

    public static void lock(int id) {
        PacketDistributor.sendToServer(new Packets.Lock(id));
    }

    public static void signal(int id) {
        PacketDistributor.sendToServer(new Packets.ShinkaiSignal(id));
    }

    public static void use(int move) {
        PacketDistributor.sendToServer(new Packets.UseMove(move));
    }
}
