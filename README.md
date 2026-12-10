# Tsurugi (Muramasa-style power armor) – Forge 1.20.1 + NeoForge 1.21.1

Two sibling projects with identical gameplay:

- `tsurugi-forge-1.20.1/` – Forge 47.3.0, Java 17, ForgeGradle 6
- `tsurugi-neoforge-1.21.1/` – NeoForge 21.1.172, Java 21, ModDevGradle

## Build

```
cd tsurugi-forge-1.20.1      # or tsurugi-neoforge-1.21.1
gradle wrapper --gradle-version 8.8   # once, if you have no wrapper
./gradlew build               # jar ends up in build/libs/
./gradlew runClient           # to test
```

**Not compiled yet.** I had no network access, so neither project has been built or run.
Expect to fix a few API mismatches. The plugin versions (`net.neoforged.moddev` 1.0.21,
NeoForge 21.1.172) may also need bumping to current ones.

## Gameplay

**Crafting**
- **Tsurugi Core**: 4 iron ingots (corners), 4 redstone (edges), 1 diamond (center).
- **Tsurugi Briefcase (Mass-Produced)**: the core surrounded by 8 leather. The briefcase is the item you carry and use.

**Carrying the briefcase** (anywhere in the inventory) turns on the sensors, range 40 blocks (64 when piloting).
Flagged entities get a see-through outline box, plus an action-bar summary and a chime for new threats:

| Colour | Meaning |
|---|---|
| Orange | Hostile (`Enemy` or MONSTER category, so modded mobs are included) |
| Red | Any mob targeting a player, or aggressive |
| Yellow | Acting: swinging its arm (mining/attacking, including other players and modded miners), a player who just broke a block, an Enderman carrying a block |
| Magenta | Danger: fusing creeper, lit TNT |
| Green | Passive / peaceful mobs (animals, villagers, calm neutrals), plus your own pets, allies and golems. Shown with their name, never in the action-bar summary or alerts |
| Purple | Any living entity added by another mod (not `minecraft:`), hostile or not. Turns **red** if it is targeting a player or flagged aggressive |

Your own pets, team members and player-made iron golems show as green (peaceful), never as threats.

**Keys**: `B` open Tsurugi storage, `V` call/dismiss the Tsurugi, `R` hold for flight and thrusters, `G` cycle the sensor ESP: entities through walls, entities in line of sight, chests only, off (then back to the start; default through walls), `X` hold to fire the arm cannons.

**Boarding**: right-click the briefcase, or press `V`. The suit engages and you get the Type-00 blade. Your own armour is
left exactly as it is. Disengage the same way. Suit pieces cannot be dropped, and the suit dissolves if you lose the
briefcase or die (your night vision / diagnosis settings are remembered).

**Size and camera**: a piloted player is 20% bigger (model, hitbox and camera height), so you stand taller than normal and need to crouch through 2-high gaps.

**Movement**: +50% speed, a jump of about 5.6 blocks (clears 5), and 2 blocks of step height. All of it needs power.

**Boosters**:  and four booster pods sit on the back. Whenever you are flying (gliding or thrusting), they shoot flame and smoke.

**Armor**: the Tsurugi armour is **separate from the armour you wear**. It is not in your armour slots: it is a layer drawn
over your own armour (you see your helmet, chestplate etc. under it) and you can equip any armour normally. Its defense
**stacks on top** of the real armour's: +24 armor points, +4 toughness, +0.2 knockback resistance (vanilla caps the armor
attribute at 30 points, and damage reduction at 80%). Unbreakable. You can see the four pieces in the first four slots of
Tsurugi Storage (display only). Fall damage is cut heavily (first 20 blocks free, then 25%). Wall crashes while gliding do 25% damage.

**Fire immunity**: while the suit is engaged you take no fire, lava, hot-floor or fireball damage and you don't burn. Free.

**Gliding**: jump again while airborne, or hold `R` in the air, to start gliding (the suit has its own glide, it does not need an elytra).

**Flight and thrusters**: hold `R`. On the ground you launch upward; once airborne you enter glide flight and the thrusters accelerate you in the direction you look (releasing `R` keeps you gliding). Flame, smoke and sound effects play.

**Tsurugi storage**: while the suit is engaged, a **Tsurugi Storage** button appears above the top-right of your inventory
screen (or press `B`). It opens a private 54-slot inventory (`ROWS` in `TsurugiStorage`); the first 4 slots show your Tsurugi
armour (display only), the rest are storage. A **Back to Inventory** button on that screen returns you to your normal inventory.
Free: no hunger cost. Contents are saved with the player, survive logout/respawn, and drop on death unless `keepInventory` is on.
It closes when the suit is dismissed; suit items can't be stored in it.

**Diagnosis**: say `run diagnosis on` / `run diagnosis off` in chat. While it is on and the suit is engaged, the Tsurugi keeps
scanning you for every harmful effect (blindness, poison, slowness, wither, hunger, nausea, weakness, mining fatigue, levitation,
darkness, unluck, plus harmful modded effects) and removes them the moment they land, reporting in chat what it cleared. Turning
it on also does one detailed sweep. Free: no hunger cost. Neutral effects such as Bad Omen are left alone. `run diagnosis` on its
own shows whether it is on. The setting is remembered.

**Night vision**: say `run nightvision on` / `run nightvision off`. While it is on and the suit is engaged you have night vision
(no particles, no icon, no flicker). Free: no hunger cost. Night vision from a potion is never removed by it. The setting is remembered.

**Names and player boxes**: every ESP box shows the entity's name on top, drawn over blocks. While you carry the briefcase, every other player on screen also gets a continuous blue box (plus the usual flag colour inside it if they are doing something).

**Locate**: type `locate X Y` in chat while suited (no slash). `X` is `feature`, `jigsaw`, `template` or `structure` (as in `/place`), or `poi` (as in `/locate poi`), `Y` is an id of that kind, vanilla or modded, e.g. `locate structure minecraft:stronghold`. Free: no hunger cost. Click the coordinates in the reply to copy them.
- `structure`: the real nearest one (same search as `/locate structure`, 100 chunks).
- `jigsaw`: nearest structure that uses that template pool, directly or through its jigsaw connections.
- `template`: nearest structure that can contain that template (via the pools it is in, or the structure named by its folder).
- `poi`: nearest point of interest of that type (villager workstations, beds, bells, nether portals...), same as `/locate poi`, within 256 blocks. Modded POI types work too.
- `feature`: nearest biome that can generate it (features have no stored positions). Accepts configured or placed feature ids.
- The pool/template index is built the first time a jigsaw or template lookup runs, so that first one can pause briefly on big modpacks.

**Chat autocomplete**: after typing `locate ` a box above the chat bar lists the kinds, and after the kind it lists matching ids (modded ones too). `Tab` completes the highlighted entry, `Up`/`Down` move the highlight. Only active while you carry the briefcase.

**Power**: runs on your hunger bar.
- Wearing the suit: 0.002 exhaustion per tick, which is about 0.6 hunger per minute.
- Gliding: 0.15 exhaustion per second.
- Slash: free (no hunger cost, including the blocks it cuts).
- Storage, diagnosis, night vision, fire immunity and locate: free.
- Arm cannons: 0.15 exhaustion per shot.
- Thruster: 0.02 exhaustion per tick (about 6 hunger per minute of continuous boosting).
- Below 5 hunger points, the thruster, slash and flight shut down. This protects you from starving.
  Armor stays on, and the blade behaves as a normal heavy sword.
- Creative mode is free.

Balance constants are at the top of `TsurugiSuit` and `SlashHandler`.

## Known limitations

- Cannon tracers and booster exhaust ignore the Particles video setting (they show on Minimal). Exhaust within 3.5 blocks of the camera is culled so it never fills the screen.
- Textures are generated placeholders: pixel-art icons and a procedural armor skin.
- Gliding shows no wings: the suit's glide is its own, so the vanilla elytra model is not drawn.
- The Tsurugi armour is drawn slightly larger over real armour so the two don't overlap; the textures are still placeholders.
- Slash direction comes from client mouse movement and is trusted by the server.
- Config uses constants, not config files.

## Extra reworks
- **Tsurugi armour slots**: the storage screen now has four armour slots (helm, frame, greaves, sabatons) to the left of the storage panel. They are display only. "Back to Inventory" sits beside the panel.
- **Glide**: the jump that leaves the ground no longer counts as the second press, so a single tap of jump no longer starts a glide. Press jump again while airborne to glide.
- **Bullets ignite**: arm cannon hits set the target on fire for 5 seconds (not fire-immune mobs).
- **No armour cap**: the armour (30) and toughness (20) attribute maximums are lifted, and vanilla's 80% damage-reduction clamp is removed, so armour above 20 keeps reducing damage. Reduction still can't pass 100% (damage never goes negative). This affects every living entity.

## Flight rework
- **Boosters**: diving is no longer capped at a constant rate. Thrust no longer limits downward speed, so gravity keeps accelerating you (terminal speed 4 blocks/tick). Glide boosting keeps your current speed when you look downwards.
- **Blade damage**: normal swing 20, swing while flying 30, downward strike while flying 50.
- **Flight camera**: while flying (boosting airborne, or gliding) mouse up/down turns the camera through a full 360 (loops), the scroll wheel rolls it, and the roll eases back to level when you stop scrolling. Your body leans and rolls with it (own view). Leaving flight restores the normal camera at once.

## Fixes
- Flight camera: looping past straight up/down no longer stalls at the vanilla pitch clamp.
- Bullets now ignite the target before the hit lands, so animals killed by a bullet drop cooked food (modded animals too, via a smelting fallback).

## Flight orientation fixes
- Other players now see your loops, lean and roll while you fly.
- Boosting into the floor no longer launches you upwards, and flight mode stays on while the boost key is held, so touching the floor or ceiling doesn't snap the camera or body. The same applies to ceilings: flight mode stays on and nothing snaps.
- Any blade strike while flying and looking downwards is a 50-damage dive strike.

## Flight camera lock
- The flight camera now stays on from take-off until you land (not just while the key is held), is applied after every other camera change, and ignores the server's position corrections when you hit a ceiling or floor, which is what used to flip the view.

- Gliding pose: the vanilla velocity-vs-view body spin is cancelled while flying, which fixes the upside-down crawl when ramming ceilings.

- Flight camera: server rollbacks while jammed against a ceiling (stale pitch) are no longer mistaken for mouse movement.

## New flight system
Flight no longer uses Minecraft's elytra / fall-flying state, so vanilla can't fight it (no elytra pose, no hitbox change, no vanilla glide checks). It uses elytra-style physics instead: dive to build speed, pull up to turn it into height, drag and gravity.
- Start: press jump again in the air, or hold the boost key while airborne. End: landing, water, or no power.
- Boost: thrust along your view up to a set speed (a dive can be faster). WASD doesn't steer; your view does.
- The body pose, camera loops and roll, other players' view and the boost flames all work from this state.

- Flight hitbox: while flying the hitbox shrinks to 0.6 x 0.6 (client and server both use it), so you fit through 1-wide shafts. The model is drawn centred on it.

- Flight collision: while flying only a head-sized box around the camera collides; the rest of the body passes through blocks, so uneven walls can't snag you. Boosting near the ground keeps you in flight (you skim along the floor and don't stand up); touching down while not boosting lands you.

## Slower flight and crash landings
- Flight is slower so chunks can keep up: thruster cruise 1.4 blocks/tick (28 blocks/s), top dive speed 2.5 blocks/tick (50 blocks/s). The constants `BOOST_SPEED` and `MAX_SPEED` at the top of `client/Flight.java` change this.
- Hitting the ground while flying at 1.0 blocks/tick or more straight down is a crash: you take damage ((speed - 1) x 10, bypassing armour), flight ends, and the block you hit explodes into a ring and burst of its own particles with a dust puff and its break sound. Skimming along the ground, or landing gently, is still safe.

## Whitelist command, vessels and souls
- `whitelist blocks <block> <true|false>` in chat (briefcase in your inventory). false stops that block being picked up while suited, true allows it again. Typing the block shows a suggestion box above the chat bar (every block with an item, modded ones included); Tab completes, Up/Down move, and after the block it suggests true / false.
- While the whitelist is not empty and the suit is on, you only pick up block items that are on it; other blocks stay on the ground. Non-block items are never affected. The list is saved per player and survives death.
- Tsurugi vessel: shapeless recipe, tsurugi core + iron helmet + chestplate + leggings + boots.
- Right-click an adult villager with an empty vessel: it dons the Tsurugi (consumes the vessel). Armed villagers can be leashed with a lead, and can't be hurt by fire or drowning.
- Boiling: lead an armed villager into water where a 5x5 square of water has a magma block directly under every block of it. After 30 seconds standing in it the villager is merged into the vessel and a Tsurugi vessel with a soul in it floats up (the tooltip says so). Leaving the pool makes the progress drain back.
- The soul vessel can be placed. Right-click it while holding a briefcase (either hand): the vessel disappears and the briefcase is marked as holding a soul (shown in its tooltip). An empty vessel says it has no soul.
- A soul in the briefcase is only recorded for now. It doesn't gate anything yet (reserved for the upcoming blacksmith NPCs, which are not in this version).

## Flight body fix
- While flying the body always faces where the camera looks (vanilla turned it towards the movement direction, which could be 90 degrees off), and the limbs no longer swing like a swimmer.

## Two briefcases, visible armed villagers
- Briefcase (Assigned to a Tsurugi) is the one that enables the suit, commands and sensors. It no longer has a recipe: you get it by assigning a briefcase to a soul vessel (it is still in the creative tab).
- Briefcase (Not Assigned) is the craftable one (leather ring around a core, the old briefcase recipe). It does nothing by itself. Right-click a placed vessel that has a soul in it (either hand): the vessel disappears and the briefcase becomes the assigned one. On an empty vessel it only tells you a soul is needed.
- A villager that dons the Tsurugi is now visibly armoured: it gets the Tsurugi helmet, chest piece, leggings and boots (drawn by a villager armour layer; the armour never drops).

## Whitelist fix
- `whitelist blocks <block> <true|false>`: false = this block is not picked up while suited, true = it is picked up again (the default). Everything not set to false is picked up as normal.

## Fixes
- Flight body: vanilla's swim lean no longer stacks on the suit's lean, so the body follows your pitch (parallel to your view).
- Briefcase (Not Assigned) now costs 8 leather (ring, empty centre); no tsurugi core.
- Flight: the vanilla swim amount is zeroed every frame while flying, so the arms stay normal instead of stroking.

## Chase assist, faster cannons, hungrier flight
- Chase assist: while flying, if your crosshair is near (within about 30 degrees, up to 200 blocks) another player who is moving away from you, your thruster speed and top speed are 2x the normal ones (2.8 and 5 blocks/tick). If they are not moving away, you keep the normal speeds. Constants at the top of `client/Flight.java`.
- Cannons fire every 2 ticks (10 shots/s, was 4/s). Each shot costs 0.18 exhaustion, so continuous fire costs 1.8/s, three times before.
- Flying costs twice the hunger: gliding 0.3 exhaustion/s (was 0.15), thrusters 0.04/tick (was 0.02).

- Cannons now fire every 3 ticks (6.7 shots/s) and each shot costs 0.6 exhaustion, so continuous fire costs 4 exhaustion/s = 1 hunger point per second.
- Each shot now costs 1.8 exhaustion: continuous fire costs 12 exhaustion/s = 3 hunger points per second.

## Visor, directional boost, speed damage
- The Tsurugi helmet has a see-through glass visor: you can see the player's head inside it (also on villagers). The visor is the translucent patch in `tsurugi_layer_1.png`, on the front of both helmet layers.
- Boost speed depends on direction: normal when level, down to half speed straight up (scales with the angle, and speed above that bleeds off while climbing), up to 1.75x straight down. Constants `ASCENT_PENALTY` / `DESCENT_BONUS` in `client/Flight.java`.
- Slash damage while flying scales with your speed: 20 at a standstill up to 70 at 2.5 blocks/tick or more (`MAX_DAMAGE`, `MAX_SPEED_FOR_DAMAGE` in `SlashHandler`). On the ground it stays 20. This replaces the old flat 30 / 50 for flying and diving swings.
- Chase boost is now 2x (was 2.5x).

## HUD, lock-on, stances, armour rework
- Flight HUD while the suit is on: altitude ladder (left), speed ladder in blocks/s (right), pitch ladder, heading strip with kanji cardinals, power readout and a reticle. The reticle sways against camera movement and eases back to the middle (`SWAY_*` constants in `client/Hud.java`).
- Lock-on (key L, rebindable): locks the entity or player closest to the crosshair if it is within about 30 degrees; L with nothing in that cone releases the lock. The locked target's ESP box is white and the reticle moves onto it (clamped to the screen edge; pointing down when it is behind you). While locked, the chase boost (2x) applies whenever the target is on screen and moving away from you, no need to look straight at it.
- The scroll wheel no longer rolls the camera. With the suit on and the Tsurugi blade in your main hand it switches stance: Freestyle, Jodan, Chudan, Gedan (hold Shift to scroll the hotbar as usual).
  - Freestyle: no buffs.
  - Jodan: +20 damage on downward strikes while flying (looking down). Nothing when flying up or level.
  - Chudan: no normal swing. While boosting, a continuous thrust hitbox (0.9 radius, 16 long) hurts what you boost into; damage scales with speed like the slash (20 up to 70).
  - Gedan: +20 damage on upward strikes while flying (looking up). Nothing when flying down or level.
  - The blade is held differently per stance through item model overrides (`tsurugi_blade_jodan/chudan/gedan.json`); the display transforms are first guesses and may need tuning. Other players see the freestyle hold.
- Armour: colder, blacker steel with panel seams, dark red shoulder bands and helmet crest; item icons darkened to match. New hardware on the back: spinning propellers behind the booster pods (spin faster in flight), swept wings, and dark red shoulder pads on the arms. The helmet visor is kept.

## Stance reach and visibility
- Jodan adds vertical reach UP and gedan adds vertical reach DOWN: the slash also hits things up to 8 blocks above (jodan) or below (gedan) you, within 6 blocks ahead and 3 to the side (`VERT_*` in `suit/Stances.java`).
- Other players now see your stance: the server tells nearby players (and anyone who starts tracking you) which stance you are in, and the blade model override uses it, so your held sword looks right to them too.

## Stance wheel, momentum, HUD tweaks
- Stances are now picked with a wheel: hold Y, move the mouse to Jodan (top), Chudan (right), Gedan (bottom) or Freestyle (left), then release Y (or click). The scroll wheel is the normal hotbar scroll again. The game does not pause while the wheel is open.
- Dive speed carries over longer when you boost upward afterwards: the climb now bleeds off at most 2.5% of your speed per tick (was 10%). `0.975` in `client/Flight.java`.
- The whole HUD sits 18 px higher (`LIFT` in `client/Hud.java`). With a lock-on the locked target's ESP label is gone (the HUD already shows its name and distance), and no sensor name is drawn over the reticle.

- Stance blade models (jodan/chudan/gedan) were re-aligned so the hand grips the handle, not the blade: each stance's translation is recomputed so the handle point sits where it does in the freestyle hold. Display transforms are still untested guesses.

- Chase multiplier lowered from 2x to 1.75x (`CHASE_MULTIPLIER` in `client/Flight.java`).

- Stance wheel now draws one fill per row span (was thousands of small fills a frame, ~9 fps). Reticle sits on the exact screen centre (only the ladders keep the 18 px lift). Climb bleed-off is now at most 0.5%/tick (`0.995` in `client/Flight.java`). Stance blade holds re-aligned again, targeting the hand position of the vanilla sword hold.

## Stance poses (replaces the stance blade models)
- The blade has its normal hold in every stance again (stance item models/overrides removed). Instead `client/StanceArms.java` poses the sword arm with vanilla arm poses: Jodan = bent arm, sword raised (block pose); Chudan = arm extended towards the camera direction (bow pose, the off arm comes up too); Gedan = arm raised so the sword hangs reversed, tip slanting down (spear-throw pose). Only vanilla poses are used, so exact angles can't be fine-tuned.
- Thrusters never remove speed you already have: the old climb bleed-off is gone, and thrust that would lower your total speed is scaled back up to the previous speed (it turns you towards the view instead).

- Boosting while carrying more speed than the thrusters' own target (e.g. after a dive) keeps adding `BOOST_ACCEL` thrust along the view each tick on top of it, up to the max speed (`client/Flight.java`).

- Climbing with the boosters is slower: while boosting the vanilla elytra pitch-to-lift conversion is off, and when carrying dive speed the extra thrust looking up is only `BOOST_ACCEL * dirFactor * 0.5` (the slow climbing speed added onto the dive speed).

## Stance animations (Player Animator, required)
- Player Animator is now a **required** mod: `playeranimator` 1.0.2+ for Forge 1.20.1, 2.0.4+ for NeoForge 1.21.1 (install it in the game; it is declared in the mods toml). The jar in `libs/` is only used to compile against (`compileOnly`); swap it for a Maven dependency if you prefer. `runClient` from Gradle won't have the library at runtime unless you add it there too.
- The old vanilla arm-pose approach (`StanceArms`) is gone. `client/StancePoses.java` builds six looping animations in code (Jodan / Chudan / Gedan, each ground + air; left-handed players get the mirror), and `client/StanceAnimations.java` plays them on every player holding the blade in the main hand while in a stance (ground/air from `onGround()`). Freestyle plays no animation (vanilla hold).
- Tuning: all angles are in the `POSE` table at the top of `StancePoses.java` ({armPitch, armYaw, armRoll, itemPitch, itemYaw, itemRoll}, radians). The item values rotate the sword in the hand. Chudan also loops a small thrust motion.

- Jodan now uses what was the Chudan animation (arm out with the thrust loop); Chudan is a new, faster forward thrust with the sword pointing straight ahead (`POSE` in `StancePoses.java`; the item pitch 0.25 is a guess to tune).
- Boosting upward: the ascent penalty is gone (`ASCENT_PENALTY = 0`) and gravity is cancelled in proportion to how far up you look, so looking straight up boosts up at the full boost speed and an angled climb rises at boost speed x sin(pitch).

- Reverted: ascending with the boosters is slower the steeper you look up (`ASCENT_PENALTY = 0.5` again) and descending is faster the steeper you look down. Gravity is still cancelled while boosting upward so a straight-up boost still climbs (at the slower speed).

- Dive speed: above the boosters' own speed it now decays much more slowly (drag 0.998/0.997 instead of 0.99/0.98), it is steered towards where you look every tick while keeping its magnitude (not while looking up, so a climb stays gentle), and with the boosters on it stacks on top of them (speed cap = `MAX_SPEED + BOOST_SPEED`, was `MAX_SPEED`). All in `client/Flight.java`.

- Dive speed is now steered towards the view when looking up too (a dive is how you gain height). It only redirects speed above the normal boost speed, never adds any. The "surplus thrust" now compares against the plain boost speed rather than the pitch-reduced target, which was giving free speed when you boosted upward from a standstill.

- Dive speed (anything above the plain boost speed) now loses exactly 0.5% a tick (`0.995` drag in `client/Flight.java`). The extra "surplus" boost thrust is removed, so the added speed only lasts as long as the dive speed itself and then settles back to normal boost speed.

- The climb bonus is back, but it only lasts as long as the dive: every block you drop while flying adds 200/150 ticks to a "dive budget" (150 blocks is about 10 seconds, capped at 600 ticks = 30 s). While the budget lasts, dive speed decays slowly (0.5% a tick) and the extra thrust keeps adding on top of it; once it runs out, speed above the normal boost speed decays at the normal rate and the extra thrust stops. `DIVE_TICKS_PER_BLOCK` / `DIVE_MAX_TICKS` in `client/Flight.java`.

- Each dive now has its own budget: the first tick of a new descent (dropping more than 0.05 blocks a tick) resets the budget, so a small dip after a big dive no longer inherits the old one. Chudan thrust hitbox is smaller: reach 16 -> 10 blocks, radius 0.9 -> 0.55 (`THRUST_REACH` / `THRUST_RADIUS` in `suit/Stances.java`).

## Damage, chudan modes, client hitboxes, flight overhaul
- Damage: jodan / gedan bonus is now +10 (down / up strikes while flying) and stacks with the speed scaling (20 -> 70 at full speed), so 80 at most. Chudan: hold left click = thrust (long, narrow: reach 10, radius 0.55), 20 + up to 70 by speed = 90; hold right click = side stance (short, wide: reach 5, radius 2.4), 20 + up to 50 = 70. Right click is blocked while chudan is active. The hold state is synced (packed into the stance value) so other players see it, and the side stance has its own animation (`StancePoses`, entry 4). `suit/Stances.java`.
- "Full speed" for damage is now the new top speed, 1.4 blocks/tick (`SlashHandler.MAX_SPEED_FOR_DAMAGE`).
- Client-registered hitboxes: the client works out what it hits (`client/ClientHits.java`) and sends the entity ids (inside the slash packet, and a new `Hits` packet for the chudan holds). The server adds those entities to its own candidates, but re-checks each one: it must be close (24 blocks), alive and hittable, and inside the server's own volume with 1.5 blocks of extra tolerance (`Stances.LAG_PAD`). Reports older than 8 ticks are ignored.
- Flight rewritten (`client/Flight.java`): no elytra physics, drag or gravity any more. Boosters accelerate you along the view: horizontal `ACCEL*cos(pitch)`, vertical `(ACCEL -/+ GRAVITY)*sin(pitch)` (looking up: lower, straight up is the lowest; looking down: higher, straight down the highest), added onto your speed and never past the top speed. With the boosters off you lose `DECEL` blocks/tick of speed each tick (and otherwise hover). Top speed 1.4 blocks/tick, 1.5x while chasing a target flying away. `ACCEL = 0.05`, `GRAVITY = 0.02`, `DECEL = 0.02`, `MAX_SPEED = 1.4`.

- Gliding is back: with the boosters off you glide like an elytra (gravity 0.08 a tick, 1% drag, dive speed capped at 2.5) until you reach the floor, instead of hovering. The speed you have is now always pointed the way you look (same size, new direction), both gliding and boosting; the booster acceleration rules are unchanged. `GLIDE_GRAVITY`, `GLIDE_DRAG`, `GLIDE_MAX_SPEED` in `client/Flight.java`.

- Gliding (boosters off) is now exactly the vanilla elytra's physics (gravity scaled by pitch, dive converts fall into speed, looking up converts speed into height and uses it up, 10% horizontal steering, drag 0.99 / 0.98), so slowing down and falling behave like an elytra. The "speed points where you look" rule now only applies while boosting. `client/Flight.java`.

- Boosting now works like a firework rocket on an elytra: the elytra physics always run, and each boosting tick adds the booster push along the view plus a pull of the velocity towards the view (vanilla rocket: +0.1*look + (1.5*look - v)*0.5; here the push is the angle-based booster acceleration and the pull aims at your current speed plus that push), still capped at the top speed. The perfect snap to the view is gone. `FIREWORK_PULL` (0.5, as vanilla) in `client/Flight.java`; lower it for a looser feel.

- Fix: strikes were stuck at base + stance bonus (20 + 10 = 30) because the speed for the damage scaling was read as "this tick's movement" at the moment the click arrived, which is 0 whenever no move packet came in that tick. Speed is now the distance covered over the last 4 server ticks (`Stances.speed`), used by normal slashes (jodan / gedan / freestyle) and both chudan holds, so jodan / gedan reach 20 + 10 + 50 = 80 at full speed.

- Damage speed no longer lags: `Stances.speed` is now the latest measured movement (distance since the position last changed, divided by the ticks that took), held for up to 3 ticks while no new movement arrives, instead of a 4-tick average.

- Top speed is now 35 blocks/s (`MAX_SPEED = 1.75` blocks/tick, 52.5 blocks/s while chasing at the 1.5x multiplier); full damage is reached at that speed too (`SlashHandler.MAX_SPEED_FOR_DAMAGE`). While boosting above the current top speed (after a dive, or when a chase ends) you now slow back down to it by `OVER_DECEL` = 0.03 blocks/tick each tick instead of staying at the higher speed.

## Combat rework, Shinkai, schematics, Rokuhara bases
- Chudan damage: left click thrust is now 20 + up to 100 by speed (120 at full speed), right click side stance 20 + up to 80 (100). `Stances.THRUST_BONUS` / `SIDE_BONUS`.
- New chat command `run pickup true/false` (needs the briefcase): with the suit on and pickup off, the suit picks up nothing at all, blocks or other items. Remembered per player, survives death. `suit/PickupToggle.java`, hooked in the chat / tick / clone events and in `VesselEvents.blocked`.
- Shinkai artifacts (`shinkai_helmet`, `_chestplate`, `_leggings`, `_boots`, `_katana`): crafting items only. A Tsurugi vessel + the five artifacts (shapeless) makes the Shinkai Tsurugi Vessel (`tsurugi_vessel_shinkai`).
- A villager armed with the Shinkai vessel gets yellow armour pieces (the armour stacks carry a `Shinkai` tag, `client/VillagerArmorLayer`). Boiled in the magma bath it drops `tsurugi_vessel_soul_shinkai`. Placed and bound to an unassigned briefcase, the briefcase carries the variant. With such a briefcase the suit is yellow: armour layers (`textures/models/armor/tsurugi_shinkai_layer_*.png`), boosters / arm cannons (`booster_shinkai.png`) and the blade (item property `tsurugi:shinkai`). Other players see it through a second marker modifier on the movement speed attribute (`TsurugiSuit.isShinkai`).
- The variant and the stat are one number on the briefcase / soul vessel / vessel block: `kind = stat * 2 + shinkai` (`suit/Stat.java`, vessel block property `kind`).
- Schematic (4 paper, shapeless). Right click opens the control panel (`client/SchematicScreen`) with Speed / Strength / Defense; the choice goes to the server (`Packets.SetStat`) and is written on the held schematic.
- Any villager wearing a Tsurugi vessel (and Shinkai the blacksmith) opens a one-slot panel on right click (`suit/NpcSlotMenu`, `NpcBox`): put a schematic in. It is saved on the villager and decides the stat of the soul vessel that drops after the bath.
- Stats (`Stat.java`): Speed: top speed 40 blocks/s, Tsurugi armour 24 -> 20.4. Strength: +10 on every blade attack (slashes, chudan thrust and side stance), top speed 30. Defense: Tsurugi armour x1.5 (24 -> 36), -10 on every blade attack. "Full speed" for damage uses the stat's own top speed. `Stat.maxSpeed` is read by `client/Flight` and by the server damage code.
- New mobs (`entity/`, all placeholder skins in `textures/entity/`): Rokuhara Soldier (walks, rifle hitscan, 6 damage, detects players at 36 blocks), Rokuhara Tsurugi (flies, patrols, climbs above its target and dives at up to 35 blocks/s; 10 + up to 30 damage by speed), Shinkai the Blacksmith (300 health boss with a boss bar, wears the yellow Tsurugi, drops all five artifacts).
- Shinkai spawns rarely in villages: every villager near a player is rolled once (1.5 %), never within 128 blocks of another one (`world/BlacksmithSpawner`).
- Rokuhara bases (`world/RokuharaGen`): 160 x 160 blocks (about twice a village) in plains, built by a server tick one chunk at a time when a player comes within 150 blocks of a site (one possible site per 40 x 40 chunks, 40 % of those, flat dry plains only). 4 corner watchtowers, a headquarters, 4 barracks, mess hall, storehouse, 2 depots, landing pads, walls with 4 gates. 30 chests (5 foods each on average; exactly 30 iron, 5 diamonds, 10 gold, redstone and coal in the whole base; the five artifacts in five different chests), 30 soldiers and 10 Tsurugi. A lodestone in the headquarters marks a finished base.

## Schematic stats add to the base, chase speed, Shinkai defense
- Schematics now add to the base instead of setting it (`suit/Stat.java`): speed +5 b/s top speed (35 -> 40) and -15 % of the Tsurugi armour, strength -5 b/s and +10 blade damage, defense +50 % of the Tsurugi armour and -10 blade damage. The armour bonus is added on top of whichever base the suit has.
- Shinkai base Tsurugi armour is double the normal one (48 instead of 24, `Stat.armor`).
- "Full speed" is no longer a constant: damage scaling (slashes, chudan), flight cap and chase all use `Stat.maxSpeed(player)`. The removed `SlashHandler.MAX_SPEED_FOR_DAMAGE` and `Flight.MAX_SPEED`.
- Chasing: your top speed is now the chased target's own top speed (their schematic included) times 1.15 (`Flight.CHASE_EXTRA`), never below your own. To know other players' stats the server syncs three more marker modifiers on the movement speed attribute (`TsurugiSuit.syncedStat`); clients read stats from those.
- Shinkai the blacksmith uses your supplied skin.
- Base loot: every one of the 30 chests holds exactly 1 iron ingot; 5 different chests hold 1 diamond each; the five artifacts are in five other chests.

## Bullets, offhand blades, real base structure, Shinkai katana
- Rokuhara soldiers now fire fast projectiles (an arrow with no pickup, 4 blocks/tick, a little gravity compensated in the aim, about 6 damage) instead of an instant hit. `entity/RokuharaSoldier`.
- Enemy Tsurugi hold a Type-00 blade in the offhand.
- Rokuhara bases are now a real worldgen structure, `tsurugi:rokuhara_base` (`world/RokuharaStructure`, `RokuharaPiece`, `ModStructures`; data in `data/tsurugi/worldgen/structure`, `structure_set` and the biome tag `has_structure/rokuhara_base`: plains and sunflower plains, one per 28 chunks with at least 12 apart). `/locate structure tsurugi:rokuhara_base` and the Tsurugi's `locate structure` find them. This replaces the earlier tick-based builder; bases only appear in newly generated chunks. The layout code is unchanged and now works through the structure piece's per-chunk callback.
- Fix: a soul vessel bound to a briefcase now always keeps the Shinkai variant. The variant bit now comes from the item type as well as its saved data (creative-tab Shinkai vessels have no data).
- With the Shinkai Tsurugi the blade you are given is `tsurugi_blade_shinkai` ("Shinkai's Katana"): the same class as the Type-00 blade, only the name and the yellow texture differ.
- Speed schematic armour is now -20 % (24 -> about 19, Shinkai 48 -> about 38).

## Musha, soldier skin, tooltips, vessels
- The enemy Rokuhara Tsurugi is now called Rokuhara Musha (lang only, the id stays `enemy_tsurugi`). It also ignores fall and fly-into-wall damage (`EnemyTsurugi.hurt`).
- Rokuhara soldiers use the supplied skin (converted from 64x32 to 64x64, left limbs mirrored from the right).
- A Shinkai briefcase says "Assigned to Shinkai." (and the schematic stat if it has one) in its tooltip.
- Tsurugi armour pieces in Tsurugi Storage now show the real armour (`client/ArmorTooltip`): the suit total (24, 48 as Shinkai, -20 % speed schematic, +50 % defense schematic) split 4/9/7/4 over the four pieces; vanilla's fixed attribute lines are removed.
- The empty vessels (normal and Shinkai) can no longer be placed (`VesselItem.place`); they only work on villagers. The soul vessel can still be placed, since that is how it is bound to a briefcase.

## More common bases
- Rokuhara bases are about 4x more common by spacing (one try per 14 chunks, at least 11 apart, was 28 / 12; 11 chunks apart keeps the 10-chunk bases from overlapping) and far fewer tries are thrown away: only the middle must be dry (edges in water or on slopes are filled in), and the allowed height difference across the site went from 9 to 24 blocks. They still need a plains / sunflower plains biome at the start. Only newly generated chunks are affected.

- Shinkai's Katana (the blade you wield as Shinkai) now uses the same texture as the Shinkai Katana crafting item (`textures/item/shinkai_katana.png`); the old yellow blade texture is no longer used by it.

## Garrison limits
- Shinkai base Tsurugi armour is 1.5x the normal (36 instead of 24); schematics add to that base.
- Soldiers stay inside the base (restriction radius 68 plus a go-back-to-base goal) and Musha patrol inside radius 76 and never above 30 blocks over the base (`EnemyTsurugi.CEILING`), both only leaving the base while they have a target. A target further than 110 (soldiers) / 150 (Musha) blocks from the base is dropped and they return.
- Garrisons are only placed when the base is generated; nothing respawns them, and peaceful difficulty no longer removes them, so once the 30 soldiers and 10 Musha are dead the base stays empty.

## Particle bullets, help command
- Soldiers shoot very fast particle bullets (`world/Bullets.java`): not entities, a list ticked by the level tick; 4 blocks a tick in 1-block steps, a trail of end rod particles, stopped by blocks, 6 damage to the first living thing that is not a soldier or Musha. Replaces the arrow.
- New chat command `tsurugi help` (briefcase needed) lists the Tsurugi's chat commands (`suit/HelpCommand.java`, lines in the lang file; add a line there and in `LINES` when adding a command).

## Musha and Shinkai hardware, jodan, ground-hugging flight
- `entity/FlyingTsurugi.java` is the shared flight AI (moved out of `EnemyTsurugi`): climb/dive attacks while chasing, patrol otherwise. `EnemyTsurugi` (Rokuhara Musha) and `ShinkaiBlacksmith` both extend it, so Shinkai uses exactly the Musha logic (dive damage 10-40 by speed, no fall damage). He keeps his boss bar, drops and right-click slot, wields Shinkai's Katana (`ModItems.SHINKAI_BLADE`) in his main hand and has no walking goals any more.
- Off duty they hover 2-4 blocks above the local ground (heightmap), are pulled back down when more than 6 above it and hop up when blocked; they only climb while chasing. The 30-block ceiling over the base stays as an upper bound. The base position is saved in the entity data (`TsHome` / `TsRadius`), so it survives reloads; Shinkai gets a 40-block home where he spawns.
- Nothing from a base despawns: all four (soldier, Musha, Shinkai) are persistent, `checkDespawn` is empty, `removeWhenFarAway` and peaceful despawn are off.
- Rendering: `client/MobBoosterLayer.java` draws the booster pods, spinning propellers (back) and wings (at waist height, `BoosterLayer.createLayer(10)`, layer `booster_mob`) on Musha (red `booster.png`) and Shinkai (yellow `booster_shinkai.png`). Props spin faster while moving.
- Jodan: Player Animator only animates players, so `MobTsurugiRenderer.JodanModel` sets the arm and leg angles after the normal animation (both arms raised, legs trailing). It is on for every armoured mob (Musha, Shinkai), not the soldiers.

## No ceiling, block breaking
- The 30-block ceiling over the base is gone for Musha and Shinkai (`CEILING` removed from `FlyingTsurugi`); chasing never had a height limit now, and patrolling stays low (2-4 blocks above ground).
- While chasing, Musha and Shinkai smash every block in their path (`FlyingTsurugi.breakAhead`, a box in front of their velocity, every 2 ticks, up to 40 blocks per pass, no drops). Unbreakable blocks (bedrock etc.) and blocks harder than obsidian stay; the `mobGriefing` gamerule must be on.

## Shinkai's moves, katana base damage 40
- Shinkai's Katana (the blade of the yellow suit) now starts at 40 damage instead of 20: slashes (`SlashHandler.base`), chudan hold damage and the plain melee attribute (39 + 1). Speed, stance and schematic bonuses come on top. The normal Type 00 blade is unchanged.
- Keys: **U** toggles the move wheel (click a sector or scroll to pick; U again closes), **V** uses the selected move (V again cancels an active geyser / barrier). Both are in the controls menu. The "Call / Dismiss Tsurugi" key used to be V; its default is now **H** (an old save that still has it on V: V is the move key while you wear the yellow suit). The selected move and its cooldown show above the hotbar.
- All of it is server side in `suit/Moves.java` (effects are ticked from the level tick); cooldowns are sent to the HUD (`MoveCd`), vacuum slow-down to clients (`MoveSlow`), V is the `UseMove` packet. Hunger cost is taken from the food bar (not in creative); a move needs that much hunger and the move's cooldown to be over.
  1. **Cutting Gale** (1/4 hunger, 25 s): a 10 wide, 6 tall, 15 long box along your aim, drifting at 3 blocks a second for about 11 s, wind particles inside, 50 damage once to everything it touches.
  2. **Tornado** (1/2, 60 s): a funnel 4 wide at the ground to 30 wide at 75 blocks, lasting 30 s, where the crosshair block is (up to 100 blocks away; nothing there: 60 blocks along the aim). Pulls everything within 25 blocks of the funnel in and around, lifts it a little, 5 damage a second inside it. The pull is weaker than boosting, so a boosting Tsurugi can leave, but it still takes the damage while close.
  3. **Vacuum** (3/4, 45 s): a 100 x 100 x 100 box fixed where you cast it, 45 s at most. While you are inside it or looking at it, everyone in it (you too) loses air 3x as fast as underwater and drowns; everyone but you has their booster speed cut to 60% (`MoveClient.speedFactor`, `FlyingTsurugi.slow`). When you are outside and look away (or die), it collapses, and the 45 s cooldown starts then.
  4. **Geyser** (1/2, 30 s, needs water within 30): the jet comes out of the water block nearest to you and grows (2 blocks a tick, up to 80) towards the point your crosshair is on, so its length follows how far away you aim and it swings as you move your mouse. 20 x 20 across, up to 20 s or until V. Everything in it is sucked towards the middle of the jet and back down towards its water, 6 damage a second. When it ends it leaves up to 5 water blocks near you. Cooldown starts when it ends.
  5. **Water barrier** (1/4, 25 s, needs water within 30): a water sphere around you for up to 30 s or until V; every hit on you is lowered by 10 (never below 0). The cooldown starts when it ends. It does not use up the water nearby.
- Shinkai himself is never hurt by gale, tornado, geyser (the vacuum does choke him). Shinkai the blacksmith uses the same moves (`Moves.think`, checked every half second, aimed at his target, chosen at random among those that are ready and in range) with their own cooldowns, plus a 6 s gap between one move and the next; his moves only hurt players, and the barrier is only used once he is below 90% health. Hunger is not used for him.

## Shinogi, geyser of water blocks
- The moves are now called **shinogi**: supernatural abilities of a Tsurugi. The keys are "Shinogi Move Wheel" (U) and "Shinogi Use" (V). Only Shinkai's Tsurugi has them so far; every check goes through `TsurugiSuit.hasShinogi`, which is where other Tsurugi (all but the default Type 88) get added.
- The geyser is made of real water blocks: a plus-shaped tube along the jet (5 blocks per half block of length, only placed in air, redone every 4 ticks as you aim), taken away again when it shrinks or ends. Placed sources spread a little as flowing water, which drains by itself once they are gone; if the server stops while a geyser is up, its blocks stay.
- The 30 blocks to water is only needed to start a geyser. Once it is active there is no distance limit at all: you can walk or fly any distance from its water (the `GEYSER_LEASH` that briefly limited this is gone). It still ends after 20 s or when you press V.
- Shinkai the blacksmith uses the same code, so his geysers are water-block jets too; he has no keys.

## Shinkai's workshop, hostile-mob targeting
- Shinkai the blacksmith no longer spawns in villages (`BlacksmithSpawner` is gone; ones that already exist stay). He now comes with **Shinkai's Workshop** (`tsurugi:shinkai_workshop`, found with /locate): a 9 x 7 cottage on a 13 x 13 plot in forest, flower forest, birch forest, old growth birch forest and dark forest (tag `has_structure/shinkai_workshop`; one try per 14 chunks, 6 apart), which holds his storage (two chests), a crafting table, an anvil, a furnace, a smithing table and a barrel. He is placed once, with the workshop, persistent, with a home of 40 blocks around the cottage.
- The storage holds 2 to 8 iron in total, 0 or 1 diamond (2 in 3 workshops get it), redstone and food, nothing else (`ShinkaiWorkshop.storage`).
- Rokuhara soldiers, Musha and Shinkai now also attack hostile mobs: anything implementing `Enemy` (all vanilla monsters and any modded monster that follows that convention), except each other (`FlyingTsurugi.isFoe`). Passive animals and neutral mobs are left alone until they attack. Players are still targets as before; the soldiers' bullets no longer hit Shinkai.

## Vacuum suffocation
- Everyone in the vacuum box now suffocates the way a block of gravel does: 1 damage every tick through the in-wall damage type (ignores armour), instead of the slow drowning. Shinkai users never suffocate: not the caster, not any other player in the yellow suit (`TsurugiSuit.hasShinogi`), and not Shinkai the blacksmith (his vacuum uses the same code). The 60% booster speed cut still applies to everyone but the caster.

## Geyser as a growing chain, boosting ignores pulls
- The geyser is now a chain of 20 x 20 pieces of water, each 4 blocks long, starting at the water block: every 2 ticks a new piece is added at the far end, heading in the direction you aim (blended half way towards it from the previous piece, `GEYSER_TURN`), so it keeps growing and bends when you aim somewhere else. The only limit is 300 pieces (1200 blocks) and the 20 s. Every piece has its own water-block tube (plus shape, in air only, at most 4000 blocks), removed when it ends. Things inside any piece are pulled to the middle of that piece and back towards the water; 6 damage a second. The old 80 block cap and the "grow to the crosshair block" behaviour are gone.
- A player who is boosting ignores the pull of tornadoes and geysers (the damage still applies), and so do the flying Musha and Shinkai the blacksmith (`Moves.pulled`). Shinkai's own tornados and geysers use the same code.

## Geyser homing
- The geyser's new pieces no longer just go outward: they head for the block under your crosshair (up to 256 blocks away), and stop growing once they get there; aim at another block and they carry on. Only when your crosshair is on nothing does it keep going straight out along your look.
- If you have an entity locked on (the lock-on key), the geyser homes in on it instead, bending towards it as it moves. The client tells the server its lock-on target when it changes (`Lock` packet, `Moves.setLock`). Shinkai the blacksmith's geyser homes in on his target the same way.

## Vacuum visuals
- The purple portal particles are gone. The cube now shows air being pushed out: streaks of wind (cloud / poof particles) blow outwards from all six faces of the 100 x 100 x 100 region, drawn near each player within about 160 blocks of it (`Vacuum.faceFx`, sent with the long-distance flag so they are visible far away).

## Chudan tunnelling
- While boosting in chudan with left or right click held (and the blade in hand, suit powered), every tick the 3 x 3 x 3 cube centred 2.5 blocks ahead of you is broken (`SlashHandler.tunnel`, called from `Stances.tick`). It follows the slash rules: no unbreakables, obsidian-class blocks, ores, ancient debris or block entities, drops as normal, and no hunger cost. Without boosting, chudan does not break blocks.

## Workshop tweak
- Shinkai's workshop now has glass blocks in its windows (were panes) and a real oak door in the entrance (the doorway is 2 high with planks above it).

## Tunnel box, no water drag
- Chudan tunnelling now breaks a 3 x 3 x 5 box along your look that starts 0.4 blocks behind your eyes (the back of your head) and ends 4.6 ahead, so a block right against you no longer traps you (`SlashHandler.tunnel(p)`). Same rules as before (no unbreakables, ores, obsidian-class, block entities; no hunger).
- Boosting works in water: flight is allowed in water while the boost key is down (client `Flight.canFly`, server `SuitEvents.canGlideNow`), and vanilla's water drag is undone each tick (`Flight.flightVelocity`), so you move as fast as in air. This includes the water of geysers and any other water block; without boosting, water works as before.

## Top speed 50, overspeed, chudan retune, tunnel box
- Base top speed is now 50 blocks/s (`Stat.BASE_SPEED` 2.5 per tick; the schematic still adds / takes 5 b/s). Everything reads it: flight cap, chase speed, speed damage scaling, Musha / Shinkai (`FlyingTsurugi.MAX_SPEED`). The booster acceleration (`ACCEL`) is unchanged, so reaching the top takes longer. Dive cap with the boosters off: 3.6 b/tick.
- Above the top speed boosting no longer pulls you back down to it (`OVER_DECEL` is gone): the boosters simply do nothing and the elytra physics (gravity, drag) slow you until you are at the top speed again, when boosting works again.
- Water: the "40 instead of 35" was a bug of mine: when I undid vanilla's water drag I stored the velocity raw, and the next tick's step() divided it by the air friction 0.91 again, adding about 10 % a tick (and the overspeed rule then kept it). The stored velocity now has the air friction applied (`Flight.airFriction`), so in water you move at exactly the same speed as in air.
- Chudan: max-speed bonus left click (thrust) +160 (180 total with the 20 base), right click (side) +140. Left click hitbox longer and narrower (reach 16, radius 0.4); right click narrower (radius 1.6, reach 5).
- Tunnelling box is now 3 wide x 4 tall x 5 long, starting 0.4 behind the eyes and ending 4.6 ahead, and raised 0.75 blocks, so a bit of wall above your head no longer holds you until you look up.

## Shinkai true form (centipede)

Say `shinkai true form true` in chat (Shinkai briefcase owners, not wearing the suit) to summon Shinkai as a dark yellow mechanical centipede (head plus six body pieces, about 50 x 7 x 7 blocks). `shinkai true form false`, or putting the Tsurugi on, sends him away.

- 700 health, regenerates 10 HP/s, fast (about 26 blocks/s), 10 damage thrashing bites, no fall damage, smashes blocks in his way (no drops, needs mobGriefing).
- Chat orders: `shinkai callback`, `shinkai follow`, `shinkai stay`, `shinkai neutral`, `shinkai defensive`, `shinkai aggressive`.
- Middle click an entity (any living entity, peaceful or modded) to signal him to attack it. Listed in `tsurugi help` for Shinkai users only.
- Aggressive means any hostile (`Enemy`) mob; peaceful mobs are only attacked when signalled.

## Shinkai / lock-on fixes

- Shinkai can be re-summoned as soon as he dies (a dying one no longer blocks `shinkai true form true`); a duplicate is still refused while one is alive.
- A middle-click signal now lasts until the target dies (no timer). Middle-clicking nothing clears it and stops all attacking until the next signal or stance order.
- Lock-on (L) needs line of sight (middle, head or feet of the entity visible); L with none in sight unlocks. Distance no longer drops a lock; it ends when the target dies, you leave the suit, or it has been out of tracking for about a minute.

## Chudan tunnel box and held wheel

- Chudan tunnelling box is now 5 wide x 6 tall x 7 long, starting 1 block behind the head and centred 2 blocks above it.
- The shinogi move wheel is open only while its key is held; letting go closes it (click or scroll still picks a move).

## Chudan, new visors, Shinkai dark gold, Masamune Tsurugi

- Chudan does nothing (no damage, no tunnelling) unless you are boosting.
- Type 88 and Shinkai helmets have no glass visor any more: opaque eyes instead (cyan for Type 88, gold for Shinkai). Shinkai's armour, wings and boosters are dark gold, with a small mechanical centipede crawling over his helmet (3D, on players, villagers and the blacksmith).
- **Masamune Tsurugi** (dark blue armour, orange eyes). Base defense 2x the Type 88 (48 vs 24, schematics still add to it), base blade damage 40, and the blade is a long odachi (6 blocks of reach instead of 4.5).
  - Its M1 slashes set what they hit on fire, animals killed by them drop their cooked food, and fire is left where the slash cuts blocks (wherever fire can hold: on solid ground or next to something flammable). Chudan thrusts and tunnelling are unchanged.
  - Items: `masamune_helmet`, `masamune_chestplate`, `masamune_leggings`, `masamune_boots`, `masamune_odachi` (crafting artifacts); `tsurugi_vessel_masamune` (shapeless: Tsurugi vessel + the five artifacts) which can NOT be placed; right-click a villager to arm them, boil them in a 5x5 magma-block water bath for `tsurugi_vessel_soul_masamune`, place that and right-click it with an unassigned briefcase for a briefcase whose tooltip says it is assigned to Masamune.
  - Briefcase kind numbers: the old `stat * 2 + shinkai` plus 8 for Masamune, so old briefcases keep working.
- **Masamune's dojo** (`tsurugi:masamune_dojo`, plains / sunflower plains / meadow / cherry grove / forest, rare): a 200 x 200 walled compound (levelled to one height) with towers and a south gate, a roofed dojo hall of about 100 x 100 in the middle (sparring ring, dais) and a workshop to the east with a forge, anvils and tables. 10 chests (6 in the dojo, 4 in the workshop), each with 16-32 iron, redstone, 1-2 diamonds and food; the four Masamune armour pieces are spread over four different chests.
  - 30 students (Type 88 Tsurugi) patrol the grounds close to the floor and go after players and hostile mobs. They line a pass up from above (jodan), level (chudan) or below (gedan), charge, and steer towards the target for 3.5 seconds (homing), holding the guard their height calls for.
  - Masamune stands on the dais, cannot be hurt and does not move until all 30 students are dead (counted in the level's saved data, so it works however far away they die). Then he fights like they do, with 600 health (2x Shinkai the blacksmith's 300) and armour 48 / toughness 8 (2x 24 / 4), sets what he hits on fire and drops his odachi.

## Split visors, Masamune's skin, six shinogi, scorpion true form

- Every Tsurugi helmet (armour layer and item icon: Type 88 cyan, Shinkai gold, Masamune orange) now has two separate angled eyes instead of one bar.
- Masamune the blacksmith uses the supplied 64x64 skin (`textures/entity/masamune_blacksmith.png`); his helmet is left off so the face and hair show, the rest of the dark blue armour is unchanged.
- **Masamune's shinogi** (same keys as Shinkai's: hold U for the wheel, V to use the selected move; six sectors in the dark blue suit). Percentages are of the wearer's maximum health ("host health"; the blacksmith counts as 40) and are true damage (armour, resistance, enchantments do not reduce it).
  - Arm Cannon (hunger 20%, 15 s): iron grenade, flies 4 blocks or until it touches something, then bursts over 8 blocks for up to 40 (falling off with distance), wielder included. Breaks no blocks.
  - Bad with the Bone (30%, 20 s): homing rib-cage projectile, 40 block range, 25% host health true damage.
  - Finger Firearms (10%, 10 s): 5 daggers, homing 5 s then straight 3 s, 5% host health each, true damage.
  - Gutted Like a Fish (40%, 40 s): target (crosshair, else locked on) within 20 blocks takes 30% host health true damage and is frozen in place for 15 s: cannot move, turn or boost, but can still swing.
  - Hot Blade (40%, 60 s from use, lasts 25 s): +5 damage on every sword hit and "Tsurugi burn" (1 true damage a second for 8 s on anything wearing a Tsurugi, which vanilla fire cannot touch).
  - Power Copying (cost = the copied move's cost, 30 s): remembers the last shinogi that hit you (Shinkai's five or Masamune's) and casts it at the strength it had; pays hunger, and any missing hunger comes out of health (never the last point).
  - Masamune the blacksmith uses all six once he is a boss, one every 5 s when one fits the distance.
- **Masamune's true form**: a black scorpion (400 health, armour 30, tail sting 25) that follows, stays, and is neutral/defensive/aggressive like Shinkai's centipede. Chat commands (briefcase must be Masamune's): `masamune true form true|false`, `masamune callback`, `masamune follow`, `masamune stay`, `masamune neutral`, `masamune defensive`, `masamune aggressive`; middle click an entity to send him after it, middle click nothing to stand him down. Putting the Tsurugi on sends him away. `help` lists them.

## Leashing and health cost

- Rokuhara Musha that get more than 110 blocks from their base's centre, and Masamune's students more than 125 blocks from the dojo's, are teleported back inside it (target dropped, chasing or not); the destination chunk is loaded first if it has to be.
- Every Masamune shinogi now costs health as well as hunger: the same share of the wielder's maximum health as of the hunger bar (20%, 30%, 10%, 40%, 40%; Power Copying pays the copied move's share). It is taken off directly and never kills (the last half heart is left); creative players pay nothing.

## Shinogi blood cost corrected

- Each Masamune move now takes true damage from the wielder's maximum health (armour ignored, never lethal): Arm Cannon 20%, Bad with the Bone 25%, Finger Firearms 5%, Gutted Like a Fish 30%, Hot Blade 40%. Power Copying takes the copied move's share (a copied Shinkai move: its hunger share). This is on top of the hunger cost and of the damage the move deals to its target.

## Dojo of 15, active Masamune, harder lasso, narrower chudan, no knock-down

- The dojo has 15 students (was 30). Masamune fights from the start: he is no longer still and invulnerable, whether or not any students are alive (students still spawn and still count in the saved data).
- Gutted Like a Fish needs the target in your crosshair (a narrow ray, no lock-on fallback) within 20 blocks.
- Chudan's damage box is narrower: thrust radius 0.3 and side stance radius 0.5 blocks (about 3 blocks wide with a normal mob's own size included).
- A flying or boosting suit takes no knock-back, and the shinogi self-damage no longer sends a velocity packet: this is what was dropping you to the ground when you used a move in the air.

## Real intestines, burn put out by water, Masamune takes fall damage

- Gutted Like a Fish now spawns a real entity, the intestines (`tsurugi:guts_rope`, a coiled mesh of gut wrapped round the target, 150 health). The target stays frozen (cannot move, turn or boost, but can still swing) until the gut is cut to pieces: slash it (or anything else that can hurt it). There is no time limit. The caster cannot cut it; it goes away when the target dies and is never saved, so a restart frees everyone.
- Tsurugi burn is put out by water, rain or a bubble column like normal fire.
- Masamune the blacksmith now takes normal fall damage (the other flying Tsurugi, and the scorpion form, still do not).

## Rope breaking NPCs, Power Copying fixed, fire-proof Tsurugi parts

- Every bound mob (Rokuhara Musha, Masamune's students and Masamune, Shinkai the blacksmith, soldiers, and any NPC added later) now cuts at its intestines every 12 ticks with its own attack damage (at least 20), so Gutted Like a Fish cannot hold them for ever. It lives in the move itself, not in each NPC class.
- Power Copying did nothing because the server dropped the sixth move (the old check allowed only Shinkai's five). Fixed. Note it still needs a shinogi to have hit you first (it says so on the action bar otherwise).
- Shinkai's and Masamune's armour and sword parts (the crafting artifacts) were not fire resistant; now every Tsurugi artifact, blade and armour piece is, in the constructors of their classes, so any future ones are too. Lava no longer destroys them.

## Relentless Masamune, lock-on that holds

- Masamune the blacksmith hunts one player until that player dies (or leaves the dimension, or goes creative): his target is never dropped by distance, the speed boost grows with the gap (1x at 24 blocks up to 3.5x past 100), and past 160 blocks he turns up 40 blocks from them. `FlyingTsurugi.relentless()` makes any other flier behave the same.
- Lock-on no longer drops when the target is out of sight or beyond the render/tracking distance (it waits up to half an hour); it only ends when the target is seen to die, you take the suit off, or you unlock.

## Chase assist for Masamune, nearest player

- Masamune's catch-up speed is now the players' chase assist: while the gap is not closing his top speed becomes the quarry's top speed (a Tsurugi pilot's real maximum, otherwise its measured speed) plus 15%, when that is faster than his own. The earlier distance-based boost is gone.
- He is relentless but always targets the closest player (checked every tick, same dimension); creative and spectator players are ignored. Past 160 blocks he still turns up 40 blocks away.

## Flying suits ignore hurt-velocity, Masamune at 300 health

- Any damage (burning included) marked the player as hurt, so the server sent its own near-zero velocity and dropped a flying or boosting suit out of the sky. Flying and boosting pilots now ignore that mark each tick, on top of taking no knock-back.
- Masamune the blacksmith has 300 health (half of 600); older saves are cut to match.

## Burn no longer knocks flyers down; blacksmith takes no fall damage

- The "hurt" mark was cleared at the start of the Masamune tick, before the burn dealt its damage, so the burn's mark survived and the server sent velocity to the client. It is now cleared at the end of the tick.
- Masamune the blacksmith is fall-proof again (this reverses the earlier "he takes fall damage" change).

## Knock-down negation for every source

- Flying or boosting pilots now ignore the server's "hurt" velocity mark from any source (burn, shots, mob hits, Shinkai and Masamune moves, anything else), cleared at both the start and the end of each level tick. Knock-back events were already cancelled.
- Held by the intestines is still the exception, as before.

## Blacksmith drops glow

- What Shinkai (the four armour pieces and the katana) and Masamune (the odachi) drop on death now has a glowing outline, which shows through blocks, so the drops are easy to find.

## Brighter drop glow, elytra homing, new Shinkai and Masamune skins

- Shinkai's drops glow gold, Masamune's odachi glows aqua (a team colour on the outline), with a pale light column above the item visible up to 160 blocks away, and the items no longer despawn. The list of glowing drops is kept in memory, so after a server restart the outline stays but the light column stops.
- Masamune's homing shots (Bone, Fingers) now fly with the vanilla elytra's physics: the nose turns toward the target at most 9 / 12 degrees a tick, gravity pulls them down, pulling up costs speed and the flight path only follows the nose gradually, so tight turns and sniping are gone.
- Shinkai's armour skin follows the navy reference: navy plates with gold trim, a gold crest, white sashes with red crests, layered shoulder plates. Masamune's follows the black reference: black plates with olive skirt, steel shoulder bands, antler crest.

## Elytra physics moved from his projectiles to his own flight

- Bone and Fingers home exactly as before (the elytra change to them is reverted).
- Masamune the blacksmith's own chase flight (climb and dive) now follows the vanilla elytra's physics: his nose turns at most 8 degrees a tick, gravity pulls him down, pulling up costs speed, his path only follows the nose gradually, and the engines push along the nose. He overshoots and has to loop round if you dodge. Patrolling and the chase-assist speed boost are unchanged.

## Original suit skins back; briefcase doubles health; Masamune damage; lock-on at any range

- The Shinkai and Masamune armour skins are back to what they were before the navy / black redesign (with the two-eye visors).
- Carrying any Tsurugi briefcase (every kind, including future ones) doubles the player's base max health (+100% of base, as an attribute modifier). Shinogi percentages are of max health, so they double with it.
- Gutted Like a Fish no longer deals damage when it binds. Finger Firearms deal half the damage (2.5% of the wielder's max health per dagger).
- Masamune's moves no longer deal true damage to targets: Bone, Fingers and the Tsurugi burn now use ordinary damage (armour applies). The grenade already did. Only the wielder's own health cost is true damage.
- Lock-on: the server tells a locked-on player where the target is every 5 ticks, so the white box, name and distance stay on screen when the client no longer holds the entity (it shows the last reported position; if the target is in an unloaded chunk it stays at the last known spot). Chase assist still needs the real entity.

## Masamune damage is flat

- Bone deals 20 damage and each finger dagger 7, no matter whose health is involved (previously a percentage of the wielder's max health, which doubled with the briefcase). Armour still applies, the grenade stays 40 with falloff, the burn 1 a second.
- Only the wielder's own cost is a percentage of the wielder's max health, and it is true damage (it ignores armour and never kills: it stops at 1 health).
- Several briefcases still give one +100% base health bonus in total (a single attribute modifier, on or off), so they cannot stack.

## Chudan hitbox is 4 blocks tall

- The chudan thrust and side stance now test a box instead of a round tube: the width is unchanged (thrust 0.3, side 0.5 radius) and the height is 0.9 up and down from the look line. With the padding a player-sized target adds, that is 4 blocks tall for both stances (about 2.8 wide for the thrust, 3.2 for the side stance). Bigger targets still get more. The client's own hit report uses the same box.

## Chudan widths 0.4 / 0.8, briefcase health 1.5x

- Chudan thrust is 0.4 wide and the side stance 0.8 wide (the box itself); the hit test counts them 0.1 wider each side, so against a player-sized target the effective width is unchanged (about 2.8 and 3.2) and the height stays 4.
- Carrying any Tsurugi briefcase now makes base max health 1.5x (30 instead of 40); it was doubled before. It is still one attribute modifier, so briefcases don't stack.


## William Burroughs' Tsurugi and GHQ Base

- **Armour set and vessel**: Burroughs chestplate, leggings, boots, helmet and wristblade. A Tsurugi vessel plus the five makes William Burroughs' vessel (it can't be placed); arm a villager with it, boil them in a 5x5 magma water bath to get the vessel with a soul.
- **Violin case**: leather, iron ingot, leather / planks, any wool, planks / three planks. Burroughs' vessel only binds to a violin case (a briefcase is rejected, and a violin case rejects other vessels). A violin case counts as a briefcase for every briefcase rule (health, commands, help).
- **Stats**: Type 88 base defence, wristblade sword 40 base damage, base max speed 60.
- **Shinogi 'The Paradox of the Tell and the Apple'**: a long, very fast bolt that re-aims itself every step (locked target, else crosshair, else nearest hostile), 125 damage on impact, drains 5% of the hunger bar per second, V again cancels, 20 s cooldown (starts when the bolt ends).
- **Equipped**: the wristblade sword and Burroughs' Crossbow are given (crossbow to the off hand or the inventory). The crossbow fires vanilla bolts aimed once at the locked target, else the nearest hostile mob, no homing.
- **True form**: six floating rifles behind you (`burroughs true form true/false`, `burroughs callback|follow|stay|neutral|defensive|aggressive`, middle click to signal). Listed in `tsurugi help`.
- **GHQ Base** (`tsurugi:ghq_base`): 160x160 modern British military compound in forests, same 30-chest layout and loot plan as the Rokuhara base, with the Burroughs set in place of Shinkai's. No inhabitants.

### GHQ garrison, arms, unbreakable parts

- GHQ Base now holds 15 GHQ Musha (Type 88 flying Tsurugi, same fighting logic and stats as Masamune's students, leash 110) and 30 soldiers (the Rokuhara soldier, same skin, same posts).
- An unassigned violin case binds to William Burroughs' soul vessel (it already did; a briefcase is rejected).
- Armoured Burroughs shows a crossbow on the left forearm and a long wristblade on the right (`BurroughsArmsLayer`, `textures/entity/burroughs_arms.png`).
- The crossbow has no durability (cannot break). The suit pieces and wristblade already have none.
- GHQ garrison is placed once per chunk per base and recorded in saved data (`tsurugi_ghq`), so it cannot respawn; killed garrison stays dead.

### Crossbow rework and unkillable rifles

- Crossbow uses the vanilla crossbow textures and item model (standby, three wind-up frames, loaded), with `pull`/`pulling`/`charged` properties registered for it, and vanilla's loaded state so the hold pose works. Hold to wind up (25 ticks), click to fire; no arrows needed.
- It looses `BurroughsBolt`: a large steel bolt, 75 damage, speed 3.2, homes on its target (lock-on, else nearest hostile mob in sight, else straight) for 60 ticks, then flies straight; 120 tick life. Quick Charge does not apply.
- The rifles pass through blocks (no suffocation), take no damage from anything including `/kill`, and heal to full each tick.

- GHQ Musha use `textures/entity/booster_ghq.png`: the Type 88 booster pods/wings with the dark crimson recoloured dark yellow (renderer takes a booster texture suffix).

### Rifles: threads, case, no arm models

- The armoured Burroughs form no longer draws a crossbow or blade on the arms (`BurroughsArmsLayer` removed); only the weapons the player holds show.
- True form: rifles spread 1.1 blocks apart, each bobbing on its own phase, each tied by a thread to a cello case drawn on the player's back (`BurroughsCaseLayer`, only while their rifles are out). The rack's owner id is synced to clients (`getOwnerEntityId`).

- Rifles are killable again (immune only to wall suffocation, falls and their owner); they still pass through blocks and heal 4 every 10 ticks.

### Case 3x height, stay sets the case down, fire bullets, musha falls, Burroughs wings

- The cello case is 3x the player's height (5.4 blocks), growing from the feet. With `burroughs stay` it is set down on the floor (synced `CASE_*` data on the rack), drawn by the rack's renderer, and the threads stay tied to it; `follow` puts it back on the player.
- Rifle bullets are flame-trailed and set the target alight *before* damage (160 ticks), so animals killed by them drop their cooked food through vanilla's on-fire loot.
- A player holding a Tsurugi briefcase/violin case without the suit on: falls are reduced by 2 blocks (so 5-block drops do nothing) and damage is halved. The suit's own fall rule is unchanged.
- Burroughs' booster wings and propellers use `booster_burroughs.png`: steel recoloured to silver and crimson to violin wood.

### Chudan drag and parry

- The chudan box's direction now trails the head: each tick it closes 30% of the gap to where you look (`Stances.DRAG_RATE`), on the server and in the client's hit report. It snaps to the head on the first tick of a thrust.
- Landing a chudan hit starts 10 ticks (0.5 s) of parry frames, renewed by every further hit. While they last all damage to you is cancelled; if something hit you, a shield/anvil clash sounds with sparks.

- Cello case resized to 1.5x the player height (2.7 blocks); thread anchor lowered to match.
