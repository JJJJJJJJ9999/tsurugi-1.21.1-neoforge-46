package net.tsurugi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.player.Input;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.tsurugi.TsurugiMod;
import net.tsurugi.net.Packets;
import net.tsurugi.suit.Stat;
import net.tsurugi.suit.TsurugiSuit;

/**
 * The Tsurugi's own flight. It does NOT use the vanilla elytra / fall-flying state at all (no elytra pose, no
 * hitbox change, no vanilla glide checks), so nothing in vanilla can fight it. It only borrows the elytra's
 * physics: dive to gain speed, pull up to turn speed into height, drag, gravity.
 *
 * The client runs the physics (like normal player movement) and tells the server when flight starts; the server
 * ends it again on landing / water / no power.
 */
@EventBusSubscriber(modid = TsurugiMod.MOD_ID, value = Dist.CLIENT)
public final class Flight {
    /** Booster acceleration along the view, blocks per tick per tick (0.05 = 0 to top speed in about 1.4 s). */
    private static final double ACCEL = 0.05;
    /** The gravity term in the vertical acceleration: looking up it takes this much off, looking down it adds this much. */
    private static final double GRAVITY = 0.02;
    /** Gliding (boosters off) uses the vanilla elytra's physics; this is only the fastest a dive can get. */
    private static final double GLIDE_MAX_SPEED = 3.6;
    /** How hard boosting pulls your velocity towards the view each tick (a firework rocket uses 0.5). */
    private static final double FIREWORK_PULL = 0.5;
    /** Straight-into-the-ground speed (blocks/tick) from which touching down is a crash. */
    private static final double CRASH_SPEED = 1.0;

    /**
     * While flying the suit uses the small 0.6 x 0.6 hitbox (vanilla's FALL_FLYING pose, set on its own without the
     * elytra flag), so you fit through 1-wide shafts. The server sets the same pose, so both sides agree.
     */
    public static final double BOX_CENTER = 0.3 * TsurugiSuit.MODEL_SCALE;
    /** Height of the middle of the drawn (1.2x) player model above its feet. */
    public static final double MODEL_CENTER = 0.9 * TsurugiSuit.MODEL_SCALE;

    /** Where the head (camera) is above the entity's origin while flying. */
    public static final double EYE = 0.4 * TsurugiSuit.MODEL_SCALE;
    /** The only part of you that collides while flying: a head-sized box around the camera. */
    private static final double HEAD_HALF_WIDTH = 0.38;
    private static final double HEAD_HALF_HEIGHT = 0.25;

    /** Chase assist: how far away a target can be and still count as "under the crosshair" (blocks). */
    private static final double CHASE_RANGE = 200.0;
    /** cos of the largest angle between your view and the target for the crosshair to count as near it (about 30 degrees). */
    private static final double CHASE_COS = 0.866;
    /** While chasing, the top speed is the target's own top speed times this (a little extra to gain on it). */
    private static final double CHASE_EXTRA = 1.15;
    private static Entity chaseTarget;
    /** Stays on for a few ticks after the target drifts out of the crosshair or stops moving away (no flicker). */
    private static final int CHASE_HOLD = 10;
    private static int chaseHold = 0;

    private static boolean flying = false;
    /** the head box was stopped vertically last tick */
    private static boolean yHit = false;
    /** the head box landed on something below while moving down */
    private static boolean grounded = false;
    private static boolean fresh = false;
    private static boolean boosting = false;
    private static int cooldown = 0;

    private Flight() {}

    public static boolean isFlying() {
        return flying;
    }

    /** Is this player flying, as seen from this client? */
    public static boolean isFlying(Entity e) {
        if (e == Minecraft.getInstance().player) return flying;
        return ClientOrient.isFlying(e.getId());
    }

    public static void setBoosting(boolean on) {
        boosting = on;
    }

    private static boolean canFly(LocalPlayer p) {
        return TsurugiSuit.isPiloting(p) && TsurugiSuit.hasPower(p) && (!p.onGround() || boosting) && (!p.isInWater() || boosting)
                && !p.isPassenger() && !p.onClimbable() && !p.getAbilities().flying
                && !p.hasEffect(MobEffects.LEVITATION);
    }

    /** Once per client tick: start flight on a second jump or the boost key while airborne; end it on landing etc. */
    public static void update(LocalPlayer p, boolean jumpEdge, boolean wantBoost) {
        if (cooldown > 0) cooldown--;
        boolean can = canFly(p);
        if (flying && (!can || (grounded && !boosting))) {
            flying = false; // landed (touching down while boosting does not end flight: you skim along the ground)
        } else if (flying && p.tickCount % 10 == 0) {
            PacketDistributor.sendToServer(new Packets.Glide()); // keeps the server's copy of the state alive
        } else if (!flying && can && cooldown == 0 && (jumpEdge || wantBoost)) {
            flying = true;
            fresh = true;
            grounded = false;
            yHit = false;
            cooldown = 5;
            PacketDistributor.sendToServer(new Packets.Glide());
        }
    }

    /**
     * Chase assist: true while a target is moving away from you and you are aiming at it. With a lock-on that is
     * the locked entity, and it only has to be on screen; without one it is a player near the crosshair. Then you fly
     * as fast as the target can go, plus a little, so you can catch up; otherwise your speed is the normal one.
     */
    private static double chaseMax(LocalPlayer p) {
        double own = Stat.maxSpeed(p);
        if (!chasing(p)) return own;
        double theirs = own;
        if (chaseTarget instanceof net.minecraft.world.entity.player.Player tp && TsurugiSuit.isPiloting(tp)) theirs = Stat.maxSpeed(tp);
        return Math.max(own, theirs * CHASE_EXTRA);
    }

    private static boolean chasing(LocalPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        boolean on = false;
        Entity lk = LockOn.target();
        if (lk != null) {
            Vec3 c = lk.getBoundingBox().getCenter();
            Vec3 to = c.subtract(eye);
            if (to.length() > 2.0 && ThreatOverlay.onScreen(c)) {
                Vec3 vel = new Vec3(lk.getX() - lk.xo, lk.getY() - lk.yo, lk.getZ() - lk.zo);
                on = vel.dot(to.normalize()) > 0.05;
                if (on) chaseTarget = lk;
            }
        } else {
            for (net.minecraft.world.entity.player.Player o : p.level().players()) {
                if (o == p || o.isSpectator() || !o.isAlive()) continue;
                Vec3 to = o.getBoundingBox().getCenter().subtract(eye);
                double d = to.length();
                if (d < 2.0 || d > CHASE_RANGE) continue;
                if (to.dot(look) / d < CHASE_COS) continue;
                Vec3 vel = new Vec3(o.getX() - o.xo, o.getY() - o.yo, o.getZ() - o.zo);
                if (vel.dot(to.normalize()) > 0.05) {
                    on = true;
                    chaseTarget = o;
                    break;
                }
            }
        }
        if (on) chaseHold = CHASE_HOLD;
        else if (chaseHold > 0) chaseHold--;
        return chaseHold > 0;
    }

    public static void reset() {
        chaseHold = 0;
        flying = false;
        boosting = false;
    }

    /**
     * Start of the local player's tick: set the velocity vanilla will then move us by.
     *
     * The boosters accelerate you along the view: horizontally by ACCEL * cos(pitch), vertically by
     * (ACCEL -/+ GRAVITY) * sin(pitch) (gravity takes from the climb and adds to the dive, so straight up is the slowest
     * acceleration and straight down the fastest). Acceleration is added to the speed you already have and never takes
     * you past the top speed. With the boosters off you only slow down, gradually.
     */
    /** The velocity step() set this tick; vanilla's water drag is undone with it (boosting is not slowed by water). */
    private static Vec3 flightVelocity;

    /**
     * What vanilla leaves after a tick in air (friction 0.91, gravity 0.08, drag 0.98): step() undoes exactly that at the
     * start of the next tick. Restoring the raw velocity instead would make it undo friction that was never applied and
     * speed you up by 10 % every tick in water.
     */
    private static Vec3 airFriction(Vec3 v) {
        return new Vec3(v.x * 0.91, yHit ? 0.0 : (v.y - 0.08) * 0.98, v.z * 0.91);
    }

    private static void step(LocalPlayer p) {
        flightVelocity = null;
        if (!flying) return;
        double maxSpeed = chaseMax(p) * MoveClient.speedFactor(); // slowed inside an enemy vacuum
        boolean thrusting = boosting && TsurugiSuit.hasPower(p);
        Vec3 act = p.getDeltaMovement();
        double vx;
        double vy;
        double vz;
        if (fresh) {
            vx = act.x;
            vy = act.y;
            vz = act.z;
            fresh = false;
        } else {
            // undo what vanilla's own air friction and gravity did to last tick's velocity (collisions stay zeroed)
            vx = act.x / 0.91;
            vz = act.z / 0.91;
            vy = yHit ? 0.0 : act.y / 0.98 + 0.08;
        }
        double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
        Vec3 look = p.getLookAngle();
        // the vanilla elytra's physics always apply: gravity scaled by pitch, diving turns the fall into speed, looking up
        // turns speed into height, the horizontal velocity eases round to the view, then drag
        double pitch = p.getXRot() * Mth.DEG_TO_RAD;
        double hLook = Math.sqrt(look.x * look.x + look.z * look.z);
        double hSpeed = Math.sqrt(vx * vx + vz * vz);
        double c = Mth.cos((float) pitch);
        c = c * c; // the view vector has length 1, so vanilla's min(1, length / 0.4) is 1
        vy += 0.08 * (-1.0 + c * 0.75);
        if (vy < 0.0 && hLook > 0.0) {
            double d = vy * -0.1 * c;
            vx += look.x * d / hLook;
            vy += d;
            vz += look.z * d / hLook;
        }
        if (pitch < 0.0 && hLook > 0.0) {
            double d = hSpeed * -Math.sin(pitch) * 0.04;
            vx -= look.x * d / hLook;
            vy += d * 3.2;
            vz -= look.z * d / hLook;
        }
        if (hLook > 0.0) {
            vx += (look.x / hLook * hSpeed - vx) * 0.1;
            vz += (look.z / hLook * hSpeed - vz) * 0.1;
        }
        vx *= 0.99;
        vy *= 0.98;
        vz *= 0.99;
        // Above the top speed (a dive, a chase that ended) the boosters do nothing and do not pull you down to it either:
        // only the elytra physics above slow you, so the extra speed fades on its own.
        if (thrusting && Math.sqrt(vx * vx + vy * vy + vz * vz) <= maxSpeed) {
            // boosting acts like a firework rocket on an elytra: every tick a push along the view plus a pull of the
            // whole velocity towards it (vanilla: +0.1 * look + (1.5 * look - v) * 0.5). The push is the booster
            // acceleration (horizontal ACCEL * cos(pitch), vertical (ACCEL -/+ GRAVITY) * sin(pitch)), and the speed
            // the pull aims for rises with it, so you build up to the top speed instead of jumping to it.
            double sin = look.y;
            double px = look.x * ACCEL;
            double py = (sin > 0.0 ? ACCEL - GRAVITY : ACCEL + GRAVITY) * sin;
            double pz = look.z * ACCEL;
            double aim = Math.min(maxSpeed, speed + Math.sqrt(px * px + py * py + pz * pz));
            vx += px + (look.x * aim - vx) * FIREWORK_PULL;
            vy += py + (look.y * aim - vy) * FIREWORK_PULL;
            vz += pz + (look.z * aim - vz) * FIREWORK_PULL;
            // boosting never takes you past the top speed
            double limit = maxSpeed;
            double nl = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (nl > limit && nl > 1.0E-9) {
                double k = limit / nl;
                vx *= k;
                vy *= k;
                vz *= k;
            }
        } else {
            double gl = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (gl > GLIDE_MAX_SPEED) {
                double k = GLIDE_MAX_SPEED / gl;
                vx *= k;
                vy *= k;
                vz *= k;
            }
        }

        // Only the head collides. The rest of the body passes through blocks (noPhysics), so uneven walls can't
        // snag you; the server skips its own collision check for you too while you fly.
        p.noPhysics = true;
        p.setOnGround(false);
        Vec3 want = new Vec3(vx, vy, vz);
        double ex = p.getX();
        double ez = p.getZ();
        // from the entity's origin up to just above the camera, so landing never leaves your feet inside the floor
        AABB head = new AABB(ex - HEAD_HALF_WIDTH, p.getY(), ez - HEAD_HALF_WIDTH,
                ex + HEAD_HALF_WIDTH, p.getY() + EYE + HEAD_HALF_HEIGHT, ez + HEAD_HALF_WIDTH);
        Vec3 allowed = Entity.collideBoundingBox(p, want, head, p.level(), List.of());
        yHit = Math.abs(allowed.y - want.y) > 1.0E-7;
        grounded = yHit && want.y < 0.0;
        if (grounded && -want.y >= CRASH_SPEED) {
            // crash landing: stop dead, end flight, and let the server do the damage and the dust
            PacketDistributor.sendToServer(new Packets.Crash((float) -want.y));
            flying = false;
            cooldown = 25;
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0.0F;
            return;
        }
        p.setDeltaMovement(allowed);
        flightVelocity = allowed;
        p.fallDistance = 0.0F;
    }

    /** After vanilla has picked this tick's pose, keep the small flight hitbox. */
    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post e) {
        if (flying && e.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player) {
            if (flightVelocity != null && p.isInWater()) p.setDeltaMovement(airFriction(flightVelocity)); // no water drag
            p.setPose(Pose.FALL_FLYING);
        }
    }

    /** No air steering with WASD while flying (like an elytra); the view steers. */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent e) {
        if (!flying) return;
        Input in = e.getInput();
        in.forwardImpulse = 0.0F;
        in.leftImpulse = 0.0F;
        in.up = false;
        in.down = false;
        in.left = false;
        in.right = false;
        in.jumping = false;
        in.shiftKeyDown = false;
        // runs after vanilla reset noPhysics for this tick and before it moves us
        if (e.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player) step(p);
    }
}
