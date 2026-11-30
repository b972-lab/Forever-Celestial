package dev.forever.celestial;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

final class Encounter {
    static final ResourceKey<Level> ARENA = ResourceKey.create(Registries.DIMENSION, ForeverCelestial.id("sanctuary"));
    private static final String RETURN = "forever_celestial_return";
    private static Encounter active;
    private final Timeline timeline;
    private final ForeverCelestial.Celestial boss;
    private final Set<UUID> players = new LinkedHashSet<>();
    private final Set<UUID> waveHits = new HashSet<>();
    private long clock = System.nanoTime();
    private double offset;
    private double vulnerabilityEnds;
    private double waveStart = -10;
    private double previousWaveRadius;
    private double warningStart;
    private Dash dash;

    private static final class Dash {
        final Vec3 origin;
        final Vec3 direction;
        final double start;
        final Set<UUID> hit = new HashSet<>();
        double travelled;

        Dash(Vec3 origin, Vec3 direction, double start) {
            this.origin = origin;
            this.direction = direction;
            this.start = start;
        }
    }
    private int next;
    private boolean debug;
    private boolean started;
    private String warning = "";
    private Vec3 strikeDirection = new Vec3(0, 0, 1);

    private Encounter(Timeline timeline, ForeverCelestial.Celestial boss) {
        this.timeline = timeline;
        this.boss = boss;
    }

    static boolean vulnerable(ForeverCelestial.Celestial boss, Entity attacker) {
        return active != null && active.boss == boss && attacker != null
                && active.players.contains(attacker.getUUID()) && active.seconds() < active.vulnerabilityEnds;
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        var root = Commands.literal("celestial").requires(source -> source.hasPermission(2));
        root.then(Commands.literal("start").executes(ctx -> start(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException())))
                .then(Commands.argument("players", EntityArgument.players())
                        .executes(ctx -> start(ctx.getSource(), EntityArgument.getPlayers(ctx, "players")))));
        root.then(Commands.literal("replay").executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            stop(ctx.getSource().getServer());
            return start(ctx.getSource(), List.of(player));
        }));
        for (String name : List.of("stop", "reset")) {
            root.then(Commands.literal(name).executes(ctx -> {
                stop(ctx.getSource().getServer());
                ctx.getSource().sendSuccess(() -> Component.literal("Sanctuary encounter cleared."), false);
                return 1;
            }));
        }
        root.then(Commands.literal("timeline").executes(ctx -> describe(ctx.getSource()))
                .then(Commands.argument("seconds", DoubleArgumentType.doubleArg(0)).executes(ctx -> {
                    if (active == null) return describe(ctx.getSource());
                    active.seek(ctx.getSource().getServer(), DoubleArgumentType.getDouble(ctx, "seconds"));
                    return describe(ctx.getSource());
                })));
        root.then(Commands.literal("debug").executes(ctx -> {
            if (active != null) {
                active.debug = !active.debug;
                active.send(ctx.getSource().getServer(), "debug", Boolean.toString(active.debug), active.seconds());
            }
            return describe(ctx.getSource());
        }));
        root.then(Commands.literal("test").then(Commands.argument("cue", StringArgumentType.word())
                .suggests((ctx, builder) -> {
                    for (String value : List.of("sweep", "ring", "lunge", "weapon", "wings", "eclipse")) {
                        if (value.startsWith(builder.getRemaining())) builder.suggest(value);
                    }
                    return builder.buildFuture();
                }).executes(ctx -> {
                    if (active == null) return describe(ctx.getSource());
                    String value = StringArgumentType.getString(ctx, "cue");
                    var cue = active.timeline.cues().stream().filter(c -> c.value().equals(value)).findFirst();
                    if (cue.isEmpty()) return fail(ctx.getSource(), "Unknown cue.");
                    active.seek(ctx.getSource().getServer(), cue.get().time());
                    return describe(ctx.getSource());
                })));
        event.getDispatcher().register(root);
    }

    private static int describe(CommandSourceStack source) {
        if (active == null) return fail(source, "No active sanctuary encounter.");
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "%.2f / %.2f s, cue %d / %d, debug %s",
                active.seconds(), active.timeline.duration(), active.next, active.timeline.cues().size(), active.debug)), false);
        return 1;
    }

    private static int fail(CommandSourceStack source, String reason) {
        source.sendFailure(Component.literal(reason));
        return 0;
    }

    private static int start(CommandSourceStack source, Collection<ServerPlayer> players) {
        if (active != null) return fail(source, "An encounter is already running.");
        if (players.isEmpty() || players.size() > 3) return fail(source, "Select one to three players.");
        if (players.stream().anyMatch(p -> !p.isAlive() || p.level().dimension().equals(ARENA))) {
            return fail(source, "Participants must be alive and outside the sanctuary.");
        }
        MinecraftServer server = source.getServer();
        ServerLevel world = server.getLevel(ARENA);
        if (world == null) return fail(source, "The sanctuary dimension is missing.");
        Timeline timeline;
        try {
            timeline = Timeline.load();
        } catch (Exception exception) {
            return fail(source, "Timeline could not be loaded: " + exception.getMessage());
        }
        Sanctuary.build(world);
        world.getEntities(ForeverCelestial.BOSS.get(), entity -> true).forEach(Entity::discard);
        var boss = ForeverCelestial.BOSS.get().create(world);
        if (boss == null) return fail(source, "The Celestial could not be created.");
        boss.moveTo(0, Sanctuary.FLOOR, 0, 0, 0);
        var hp = boss.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(28 + 12 * (players.size() - 1));
        boss.setHealth(boss.getMaxHealth());
        if (!world.addFreshEntity(boss)) return fail(source, "The Celestial could not enter the sanctuary.");
        active = new Encounter(timeline, boss);
        int index = 0;
        for (ServerPlayer player : players) {
            storeReturn(player);
            active.players.add(player.getUUID());
            player.teleportTo(world, (index++ - (players.size() - 1) * .5) * 2, Sanctuary.FLOOR, 10, 180, 0);
        }
        // Give both clients and the server time to stream the sanctuary before the first shot.
        active.clock = System.nanoTime() + 3_000_000_000L;
        return 1;
    }

    private static void storeReturn(ServerPlayer player) {
        CompoundTag spot = new CompoundTag();
        spot.putString("dimension", player.level().dimension().location().toString());
        spot.putDouble("x", player.getX());
        spot.putDouble("y", player.getY());
        spot.putDouble("z", player.getZ());
        spot.putFloat("yaw", player.getYRot());
        spot.putFloat("pitch", player.getXRot());
        player.getPersistentData().put(RETURN, spot);
    }

    private static void restore(ServerPlayer player) {
        if (!player.isAlive()) return;
        CompoundTag data = player.getPersistentData();
        CompoundTag spot = data.getCompound(RETURN);
        if (data.contains(RETURN)) {
            var location = ResourceLocation.tryParse(spot.getString("dimension"));
            ServerLevel world = location == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, location));
            if (world != null && !world.dimension().equals(ARENA)) {
                player.teleportTo(world, spot.getDouble("x"), spot.getDouble("y"), spot.getDouble("z"),
                        spot.getFloat("yaw"), spot.getFloat("pitch"));
                data.remove(RETURN);
                return;
            }
        }
        if (player.level().dimension().equals(ARENA)) {
            ServerLevel overworld = player.server.overworld();
            var spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + .5, spawn.getY(), spawn.getZ() + .5, 0, 0);
        }
        data.remove(RETURN);
    }

    @SubscribeEvent
    public static void clonePlayer(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone event) {
        var original = event.getOriginal().getPersistentData();
        if (original.contains(RETURN)) event.getEntity().getPersistentData().put(RETURN, original.getCompound(RETURN).copy());
        if (active != null) active.players.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void logout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (active != null) active.players.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent public static void shutdown(ServerStoppingEvent event) { stop(event.getServer()); }

    private static void stop(MinecraftServer server) {
        if (active == null) return;
        Encounter encounter = active;
        active = null;
        encounter.send(server, "stop", "", 0);
        encounter.boss.discard();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (encounter.players.contains(player.getUUID())) restore(player);
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (active == null || !active.players.contains(player.getUUID())) {
                if (player.getPersistentData().contains(RETURN) || player.level().dimension().equals(ARENA)) restore(player);
            } else if (!player.isAlive() || !player.level().dimension().equals(ARENA)) {
                active.players.remove(player.getUUID());
                PacketDistributor.sendToPlayer(player, new ForeverCelestial.Signal("stop", "", 0));
                if (player.isAlive()) restore(player);
            } else if (player.getY() < Sanctuary.FLOOR - 4 || Math.hypot(player.getX(), player.getZ()) > 36) {
                player.teleportTo((ServerLevel) player.level(), 0, Sanctuary.FLOOR, 13, 180, 0);
                player.fallDistance = 0;
            }
        }
        if (active != null) active.advance(server);
    }

    private double seconds() {
        return Math.max(0, offset + (System.nanoTime() - clock) / 1_000_000_000.0);
    }

    private void seek(MinecraftServer server, double time) {
        started = true;
        offset = Math.min(time, timeline.duration());
        clock = System.nanoTime();
        next = 0;
        warning = "";
        vulnerabilityEnds = 0;
        waveStart = -10;
        dash = null;
        boss.moveTo(0, Sanctuary.FLOOR, 0, 0, 0);
        send(server, "seek", Double.toString(timeline.duration()), offset);
        String form = "";
        while (next < timeline.cues().size() && timeline.cues().get(next).time() < offset) {
            var cue = timeline.cues().get(next++);
            if (cue.type().equals("form")) form = cue.value();
        }
        if (!form.isEmpty()) send(server, "form", form, offset);
    }

    private void advance(MinecraftServer server) {
        if (!started) {
            if (System.nanoTime() < clock) return;
            started = true;
            clock = System.nanoTime();
            send(server, "start", "", timeline.duration());
            if (debug) send(server, "debug", "true", 0);
        }
        double now = seconds();
        if (now >= timeline.duration() || participants(server).isEmpty() || !boss.isAlive()) {
            stop(server);
            return;
        }
        while (next < timeline.cues().size() && timeline.cues().get(next).time() <= now) {
            var cue = timeline.cues().get(next++);
            if (cue.type().equals("warn")) {
                dash = null;
                warning = cue.value();
                warningStart = now;
                var target = participants(server).stream().min(Comparator.comparingDouble(boss::distanceToSqr));
                if (warning.equals("lunge")) {
                    boss.moveTo(-8, Sanctuary.FLOOR, -5, boss.getYRot(), 0);
                } else {
                    boss.moveTo(0, Sanctuary.FLOOR, 0, boss.getYRot(), 0);
                }
                target.ifPresent(player -> {
                    Vec3 difference = player.position().subtract(boss.position());
                    Vec3 direction = new Vec3(difference.x, 0, difference.z).normalize();
                    if (direction.lengthSqr() > 0) strikeDirection = direction;
                });
                float yaw = (float) Math.toDegrees(Math.atan2(-strikeDirection.x, strikeDirection.z));
                boss.setYRot(yaw);
                boss.setYHeadRot(yaw);
                boss.setYBodyRot(yaw);
            }
            if (cue.type().equals("hit")) {
                boolean ready = cue.value().equals(warning) && now - cue.time() < .35
                        && now - warningStart >= .75;
                warning = "";
                if (!ready) {
                    send(server, "feint", "", now);
                    continue;
                }
                impact(server, cue.value(), now);
            }
            send(server, cue.type(), cue.value(), cue.time());
        }
        if (dash != null) tickDash(server, now);
        double radius = (now - waveStart) * Attack.WAVE_SPEED;
        if (radius > 0 && previousWaveRadius < Attack.WAVE_DISTANCE) {
            radius = Math.min(radius, Attack.WAVE_DISTANCE);
            for (ServerPlayer player : participants(server)) {
                double distance = player.position().multiply(1, 0, 1).distanceTo(boss.position().multiply(1, 0, 1));
                if (distance >= previousWaveRadius - 1.1 && distance <= radius + 1.1
                        && waveHits.add(player.getUUID()) && player.getY() < Sanctuary.FLOOR + .52) {
                    player.hurt(player.damageSources().magic(), 5);
                }
            }
            previousWaveRadius = radius;
        }
    }

    private List<ServerPlayer> participants(MinecraftServer server) {
        return players.stream().map(server.getPlayerList()::getPlayer)
                .filter(p -> p != null && p.isAlive() && p.level().dimension().equals(ARENA)).toList();
    }

    private void impact(MinecraftServer server, String attack, double now) {
        if (attack.equals("lunge")) {
            vulnerabilityEnds = now;
            dash = new Dash(boss.position(), strikeDirection, now);
            return;
        }
        vulnerabilityEnds = now + 1.35;
        if (attack.equals("ring")) {
            waveStart = now;
            previousWaveRadius = 0;
            waveHits.clear();
            return;
        }
        for (ServerPlayer player : participants(server)) {
            Vec3 delta = player.position().subtract(boss.position());
            if (delta.dot(strikeDirection) >= 0 && Math.hypot(delta.x, delta.z) <= Attack.SWEEP_RADIUS
                    && delta.y <= 2.5) deflectOrHurt(server, player, boss.position(), now);
        }
    }

    private void tickDash(MinecraftServer server, double now) {
        Dash motion = dash;
        double end = Math.min(Attack.DASH_DISTANCE, (now - motion.start) / Attack.DASH_DURATION * Attack.DASH_DISTANCE);
        if (end <= motion.travelled) return;
        Vec3 from = motion.origin.add(motion.direction.scale(motion.travelled));
        Vec3 step = motion.origin.add(motion.direction.scale(end));
        for (ServerPlayer player : participants(server)) {
            Vec3 delta = player.position().subtract(motion.origin);
            double forward = delta.dot(motion.direction);
            double lateral = Math.abs(delta.x * motion.direction.z - delta.z * motion.direction.x);
            if (forward < motion.travelled - .7 || forward > end + .7 || lateral >= Attack.DASH_WIDTH
                    || delta.y > 1.7 || !motion.hit.add(player.getUUID())) continue;
            if (deflectOrHurt(server, player, from, now)) {
                dash = null;
                return;
            }
        }
        boss.moveTo(step.x, step.y, step.z, boss.getYRot(), 0);
        motion.travelled = end;
        if (end >= Attack.DASH_DISTANCE) {
            vulnerabilityEnds = now + 1.35;
            dash = null;
        }
    }

    private boolean deflectOrHurt(MinecraftServer server, ServerPlayer player, Vec3 origin, double now) {
        Vec3 view = player.getViewVector(1).multiply(1, 0, 1).normalize();
        Vec3 towardPlayer = player.position().subtract(origin).multiply(1, 0, 1).normalize();
        if (player.isBlocking() && player.getTicksUsingItem() <= 13 && view.dot(towardPlayer) < -.35) {
            vulnerabilityEnds = now + 2.5;
            send(server, "parry", "", now);
            return true;
        }
        player.hurt(player.damageSources().mobAttack(boss), 7);
        return false;
    }

    private void send(MinecraftServer server, String kind, String value, double time) {
        for (UUID id : players) {
            var player = server.getPlayerList().getPlayer(id);
            if (player != null) PacketDistributor.sendToPlayer(player, new ForeverCelestial.Signal(kind, value, time));
        }
    }
}
