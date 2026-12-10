package net.tsurugi.net;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.tsurugi.TsurugiMod;

public final class Packets {
    private Packets() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(TsurugiMod.MOD_ID, path));
    }

    /** C2S: player clicked with the blade; angle = measured swing direction in degrees. */
    public record Slash(int angle, int[] hits) implements CustomPacketPayload {
        public static final Type<Slash> TYPE = payloadType("slash");
        public static final StreamCodec<FriendlyByteBuf, Slash> CODEC = StreamCodec.of(
                (b, m) -> {
                    b.writeInt(m.angle);
                    writeIds(b, m.hits);
                },
                b -> new Slash(b.readInt(), readIds(b)));

        @Override
        public Type<Slash> type() {
            return TYPE;
        }
    }

    /** C2S: entities the client's own hitbox says the chudan thrust / side stance is touching (the server re-checks). */
    public record Hits(int[] ids) implements CustomPacketPayload {
        public static final Type<Hits> TYPE = payloadType("hits");
        public static final StreamCodec<FriendlyByteBuf, Hits> CODEC =
                StreamCodec.of((b, m) -> writeIds(b, m.ids), b -> new Hits(readIds(b)));

        @Override
        public Type<Hits> type() {
            return TYPE;
        }
    }

    static void writeIds(FriendlyByteBuf b, int[] ids) {
        int n = Math.min(ids.length, 32);
        b.writeVarInt(n);
        for (int i = 0; i < n; i++) b.writeVarInt(ids[i]);
    }

    static int[] readIds(FriendlyByteBuf b) {
        int n = b.readVarInt();
        if (n < 0 || n > 32) throw new IllegalArgumentException("too many hit ids");
        int[] ids = new int[n];
        for (int i = 0; i < n; i++) ids[i] = b.readVarInt();
        return ids;
    }

    /** C2S: the sword stance picked with the scroll wheel. */
    public record Stance(int id) implements CustomPacketPayload {
        public static final Type<Stance> TYPE = payloadType("stance");
        public static final StreamCodec<FriendlyByteBuf, Stance> CODEC =
                StreamCodec.of((b, m) -> b.writeInt(m.id), b -> new Stance(b.readInt()));

        @Override
        public Type<Stance> type() {
            return TYPE;
        }
    }

    /** S2C: which stance a nearby player is in. */
    public record StanceSync(int id, int stance) implements CustomPacketPayload {
        public static final Type<StanceSync> TYPE = payloadType("stance_sync");
        public static final StreamCodec<FriendlyByteBuf, StanceSync> CODEC = StreamCodec.of(
                (b, m) -> { b.writeInt(m.id); b.writeInt(m.stance); },
                b -> new StanceSync(b.readInt(), b.readInt()));

        @Override
        public Type<StanceSync> type() {
            return TYPE;
        }
    }

    /** C2S: thruster key state (re-sent every few ticks while held). */
    public record Boost(boolean on) implements CustomPacketPayload {
        public static final Type<Boost> TYPE = payloadType("boost");
        public static final StreamCodec<FriendlyByteBuf, Boost> CODEC =
                StreamCodec.of((b, m) -> b.writeBoolean(m.on), b -> new Boost(b.readBoolean()));

        @Override
        public Type<Boost> type() {
            return TYPE;
        }
    }

    /** C2S: arm cannon trigger state (re-sent every few ticks while held). */
    public record Cannon(boolean on) implements CustomPacketPayload {
        public static final Type<Cannon> TYPE = payloadType("cannon");
        public static final StreamCodec<FriendlyByteBuf, Cannon> CODEC =
                StreamCodec.of((b, m) -> b.writeBoolean(m.on), b -> new Cannon(b.readBoolean()));

        @Override
        public Type<Cannon> type() {
            return TYPE;
        }
    }

    /** C2S: board / disengage keybind. */
    public record Toggle() implements CustomPacketPayload {
        public static final Type<Toggle> TYPE = payloadType("toggle");
        public static final StreamCodec<FriendlyByteBuf, Toggle> CODEC = StreamCodec.unit(new Toggle());

        @Override
        public Type<Toggle> type() {
            return TYPE;
        }
    }

    /** C2S: open the Tsurugi storage (button / key). */
    public record OpenStorage() implements CustomPacketPayload {
        public static final Type<OpenStorage> TYPE = payloadType("open_storage");
        public static final StreamCodec<FriendlyByteBuf, OpenStorage> CODEC = StreamCodec.unit(new OpenStorage());

        @Override
        public Type<OpenStorage> type() {
            return TYPE;
        }
    }

    /** C2S: the chat autocomplete wants the id list for one kind (0 feature, 1 jigsaw, 2 template, 3 structure). */
    public record LocateRequest(byte kind) implements CustomPacketPayload {
        public static final Type<LocateRequest> TYPE = payloadType("locate_request");
        public static final StreamCodec<FriendlyByteBuf, LocateRequest> CODEC =
                StreamCodec.of((b, m) -> b.writeByte(m.kind), b -> new LocateRequest(b.readByte()));

        @Override
        public Type<LocateRequest> type() {
            return TYPE;
        }
    }

    /** S2C: the ids for one kind, sorted, for the chat autocomplete. */
    public record LocateList(byte kind, List<String> ids) implements CustomPacketPayload {
        public static final Type<LocateList> TYPE = payloadType("locate_list");
        public static final StreamCodec<FriendlyByteBuf, LocateList> CODEC = StreamCodec.of(
                (b, m) -> {
                    b.writeByte(m.kind);
                    b.writeVarInt(m.ids.size());
                    for (String s : m.ids) b.writeUtf(s);
                },
                b -> {
                    byte kind = b.readByte();
                    int n = b.readVarInt();
                    List<String> ids = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) ids.add(b.readUtf());
                    return new LocateList(kind, ids);
                });

        @Override
        public Type<LocateList> type() {
            return TYPE;
        }
    }

    /** C2S: start gliding (jump again in the air, or thruster key while airborne). The server checks everything. */
    public record Glide() implements CustomPacketPayload {
        public static final Type<Glide> TYPE = payloadType("glide");
        public static final StreamCodec<FriendlyByteBuf, Glide> CODEC = StreamCodec.unit(new Glide());

        @Override
        public Type<Glide> type() {
            return TYPE;
        }
    }

    /** S2C: entity ids + category (see ThreatScanner) the sensors currently flag. */
    public record Threats(int[] ids, byte[] cats) implements CustomPacketPayload {
        public static final Type<Threats> TYPE = payloadType("threats");
        public static final StreamCodec<FriendlyByteBuf, Threats> CODEC = StreamCodec.of(
                (b, m) -> {
                    b.writeVarInt(m.ids.length);
                    for (int i = 0; i < m.ids.length; i++) {
                        b.writeVarInt(m.ids[i]);
                        b.writeByte(m.cats[i]);
                    }
                },
                b -> {
                    int n = b.readVarInt();
                    int[] ids = new int[n];
                    byte[] cats = new byte[n];
                    for (int i = 0; i < n; i++) {
                        ids[i] = b.readVarInt();
                        cats[i] = b.readByte();
                    }
                    return new Threats(ids, cats);
                });

        @Override
        public Type<Threats> type() {
            return TYPE;
        }
    }

    /** C2S: my flight camera state (true pitch, roll); relayed to everyone who can see me. */
    public record Orient(float pitch, float roll, boolean on) implements CustomPacketPayload {
        public static final Type<Orient> TYPE = payloadType("orient");
        public static final StreamCodec<FriendlyByteBuf, Orient> CODEC = StreamCodec.of(
                (b, m) -> { b.writeFloat(m.pitch); b.writeFloat(m.roll); b.writeBoolean(m.on); },
                b -> new Orient(b.readFloat(), b.readFloat(), b.readBoolean()));

        @Override
        public Type<Orient> type() {
            return TYPE;
        }
    }

    /** S2C: another player's flight orientation. */
    public record OrientSync(int id, float pitch, float roll, boolean on) implements CustomPacketPayload {
        public static final Type<OrientSync> TYPE = payloadType("orient_sync");
        public static final StreamCodec<FriendlyByteBuf, OrientSync> CODEC = StreamCodec.of(
                (b, m) -> { b.writeInt(m.id); b.writeFloat(m.pitch); b.writeFloat(m.roll); b.writeBoolean(m.on); },
                b -> new OrientSync(b.readInt(), b.readFloat(), b.readFloat(), b.readBoolean()));

        @Override
        public Type<OrientSync> type() {
            return TYPE;
        }
    }

    /** C2S: I hit the ground while flying at this speed (blocks/tick). */
    public record Crash(float speed) implements CustomPacketPayload {
        public static final Type<Crash> TYPE = payloadType("crash");
        public static final StreamCodec<FriendlyByteBuf, Crash> CODEC = StreamCodec.of(
                (b, m) -> b.writeFloat(m.speed),
                b -> new Crash(b.readFloat()));

        @Override
        public Type<Crash> type() {
            return TYPE;
        }
    }

    /** C2S: the stat picked on the schematic panel (0 none, 1 speed, 2 strength, 3 defense). */
    public record SetStat(int stat) implements CustomPacketPayload {
        public static final Type<SetStat> TYPE = payloadType("set_stat");
        public static final StreamCodec<FriendlyByteBuf, SetStat> CODEC =
                StreamCodec.of((b, m) -> b.writeVarInt(m.stat), b -> new SetStat(b.readVarInt()));

        @Override
        public Type<SetStat> type() {
            return TYPE;
        }
    }

    /** C2S: V, use the selected Shinkai move. */
    public record UseMove(int move) implements CustomPacketPayload {
        public static final Type<UseMove> TYPE = payloadType("use_move");
        public static final StreamCodec<FriendlyByteBuf, UseMove> CODEC =
                StreamCodec.of((b, m) -> b.writeByte(m.move), b -> new UseMove(b.readByte()));

        @Override
        public Type<UseMove> type() {
            return TYPE;
        }
    }

    /** S2C: a move went on cooldown for this many ticks. */
    public record MoveCd(int move, int ticks) implements CustomPacketPayload {
        public static final Type<MoveCd> TYPE = payloadType("move_cd");
        public static final StreamCodec<FriendlyByteBuf, MoveCd> CODEC = StreamCodec.of(
                (b, m) -> { b.writeByte(m.move); b.writeVarInt(m.ticks); },
                b -> new MoveCd(b.readByte(), b.readVarInt()));

        @Override
        public Type<MoveCd> type() {
            return TYPE;
        }
    }

    /** S2C: caught in a vacuum, boosters slowed for this many ticks. */
    public record MoveSlow(int ticks) implements CustomPacketPayload {
        public static final Type<MoveSlow> TYPE = payloadType("move_slow");
        public static final StreamCodec<FriendlyByteBuf, MoveSlow> CODEC =
                StreamCodec.of((b, m) -> b.writeVarInt(m.ticks), b -> new MoveSlow(b.readVarInt()));

        @Override
        public Type<MoveSlow> type() {
            return TYPE;
        }
    }

    /** S2C: where the locked-on entity is (it may be too far for the client to hold it), so the lock stays visible. */
    public record LockPos(int id, double x, double y, double z, float w, float h, String name) implements CustomPacketPayload {
        public static final Type<LockPos> TYPE = payloadType("lock_pos");
        public static final StreamCodec<FriendlyByteBuf, LockPos> CODEC = StreamCodec.of(
                (b, m) -> { b.writeVarInt(m.id); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); b.writeFloat(m.w); b.writeFloat(m.h); b.writeUtf(m.name, 100); },
                b -> new LockPos(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readUtf(100)));

        @Override
        public Type<LockPos> type() {
            return TYPE;
        }
    }

    /** C2S: the entity the client has locked on to (-1 for none). */
    public record Lock(int id) implements CustomPacketPayload {
        public static final Type<Lock> TYPE = payloadType("lock");
        public static final StreamCodec<FriendlyByteBuf, Lock> CODEC =
                StreamCodec.of((b, m) -> b.writeVarInt(m.id + 1), b -> new Lock(b.readVarInt() - 1));

        @Override
        public Type<Lock> type() {
            return TYPE;
        }
    }

    /** C2S: middle click on an entity, Shinkai's signal to attack it. */
    public record ShinkaiSignal(int id) implements CustomPacketPayload {
        public static final Type<ShinkaiSignal> TYPE = payloadType("shinkai_signal");
        public static final StreamCodec<FriendlyByteBuf, ShinkaiSignal> CODEC =
                StreamCodec.of((b, m) -> b.writeVarInt(m.id + 1), b -> new ShinkaiSignal(b.readVarInt() - 1));

        @Override
        public Type<ShinkaiSignal> type() {
            return TYPE;
        }
    }
}
