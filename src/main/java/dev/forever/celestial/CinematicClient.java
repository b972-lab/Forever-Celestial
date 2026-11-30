package dev.forever.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.util.Locale;
import java.util.Properties;

@Mod(value = ForeverCelestial.ID, dist = Dist.CLIENT)
public final class CinematicClient {
    static String form = "";
    static String attack = "";
    static double attackAt = -100;
    static double impact = -100;
    static double parriedAt = -100;
    static float effectAmount = .8f;
    private static long clock;
    private static double offset;
    private static double end;
    private static double wordAt;
    private static final Style DIALOGUE = Style.EMPTY.withFont(ForeverCelestial.id("dialogue"));
    private static String word = "";
    private static boolean skip;
    private static boolean debug;
    private static boolean active;
    private SimpleSoundInstance score;
    private SimpleSoundInstance voice;
    private PostChain chain;
    private int width;
    private int height;
    private boolean shaderFailed;
    private final Properties settings = new Properties();

    public CinematicClient(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(ForeverCelestial.BOSS.get(), CelestialRenderer::new));
        NeoForge.EVENT_BUS.register(this);
        ClientSignals.listener = this::signal;
        var file = FMLPaths.CONFIGDIR.get().resolve("forever_celestial-client.properties");
        if (Files.isRegularFile(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                settings.load(reader);
            } catch (Exception exception) {
                LogUtils.getLogger().warn("Could not load Celestial client preferences", exception);
            }
        }
        effectAmount = amount("effects", .8f);
    }

    private boolean enabled(String name, boolean fallback) {
        return Boolean.parseBoolean(settings.getProperty(name, Boolean.toString(fallback)));
    }

    private float amount(String name, float fallback) {
        try {
            float value = Float.parseFloat(settings.getProperty(name, Float.toString(fallback)));
            return Float.isFinite(value) ? Mth.clamp(value, 0, 1) : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    static double time() {
        return active ? offset + (System.nanoTime() - clock) / 1e9 : 0;
    }

    private static SoundEvent sound(String path) {
        return SoundEvent.createVariableRangeEvent(ForeverCelestial.id(path));
    }

    private void signal(ForeverCelestial.Signal signal) {
        var audio = Minecraft.getInstance().getSoundManager();
        if (!active && !signal.kind().equals("start") && !signal.kind().equals("seek")) return;
        switch (signal.kind()) {
            case "start", "seek" -> {
                clear();
                active = true;
                offset = signal.kind().equals("start") ? 0 : signal.time();
                end = signal.kind().equals("start") ? signal.time() : Double.parseDouble(signal.value());
                clock = System.nanoTime();
                if (offset == 0 && amount("music", .75f) > 0) {
                    score = SimpleSoundInstance.forUI(sound("score"), 1, amount("music", .75f));
                    audio.play(score);
                }
            }
            case "stop" -> clear();
            case "form" -> form = signal.value();
            case "warn" -> {
                attack = signal.value();
                attackAt = time();
                float pitch = switch (attack) {
                    case "ring" -> .55f;
                    case "lunge" -> 1.45f;
                    default -> .96f;
                };
                audio.play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, pitch, .40f));
            }
            case "feint" -> {
                attack = "";
                attackAt = -100;
            }
            case "hit" -> {
                impact = time();
                switch (attack) {
                    case "lunge" -> audio.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_SWEEP, .66f, .90f));
                    case "ring" -> audio.play(SimpleSoundInstance.forUI(SoundEvents.TRIDENT_THUNDER.value(), .65f, .48f));
                    default -> audio.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_SWEEP, .92f, .85f));
                }
            }
            case "parry" -> {
                parriedAt = time();
                word = "PARRIED";
                wordAt = time();
                audio.play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.55f, .8f));
            }
            case "debug" -> debug = Boolean.parseBoolean(signal.value());
            case "word" -> {
                word = signal.value();
                wordAt = time();
                String key = word.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
                if (amount("dialogue", .85f) > 0 && !key.isEmpty()) {
                    if (voice != null) audio.stop(voice);
                    voice = SimpleSoundInstance.forUI(sound(key), 1, amount("dialogue", .85f));
                    audio.play(voice);
                }
            }
        }
    }

    private void clear() {
        var audio = Minecraft.getInstance().getSoundManager();
        if (score != null) audio.stop(score);
        if (voice != null) audio.stop(voice);
        score = null;
        voice = null;
        active = false;
        skip = false;
        debug = false;
        word = "";
        form = "";
        attack = "";
        impact = attackAt = parriedAt = -100;
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }

    @SubscribeEvent
    public void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!active) return;
        if (mc.level == null || (mc.player != null && !mc.player.isAlive()) || time() > end + 2) {
            clear();
            return;
        }
        if (GLFW.glfwGetKey(mc.getWindow().getWindow(), GLFW.GLFW_KEY_F8) == GLFW.GLFW_PRESS) skip = true;
    }

    @SubscribeEvent
    public void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private boolean shot() {
        double time = time();
        return active && !skip && enabled("camera", true) && (time < CinematicShots.HANDOFF_END || time >= CinematicShots.FINALE && time < end);
    }

    @SubscribeEvent
    public void angles(ViewportEvent.ComputeCameraAngles event) {
        if (!active) return;
        double t = time();
        if (shot()) {
            var frame = CinematicShots.at(t);
            Vec3 direction = frame.target().subtract(frame.eye());
            float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
            float pitch = (float) Math.toDegrees(-Math.atan2(direction.y, Math.hypot(direction.x, direction.z)));
            float blend = t < CinematicShots.FINALE ? (float) CinematicShots.handoff(t) : 0;
            event.setYaw(yaw + Mth.wrapDegrees(event.getYaw() - yaw) * blend);
            event.setPitch(Mth.lerp(blend, pitch, event.getPitch()));
            event.setRoll((float) (frame.roll() * (1 - blend) * amount("shake", .65f)));
        } else {
            double age = t - impact;
            if (age >= 0 && age < .33) {
                float strength = (float) (1 - age / .33) * amount("shake", .65f);
                event.setRoll(event.getRoll() + (float) Math.sin(age * 72) * strength * 4);
                event.setPitch(event.getPitch() + (float) Math.cos(age * 54) * strength * 2);
            }
        }
    }

    @SubscribeEvent
    public void fov(ViewportEvent.ComputeFov event) {
        if (shot()) {
            double t = time();
            var frame = CinematicShots.at(t);
            double blend = t < CinematicShots.FINALE ? CinematicShots.handoff(t) : 0;
            // The vanilla camera position is already available at this event.
            event.getCamera().setPosition(frame.eye().lerp(event.getCamera().getPosition(), blend));
            event.setFOV(Mth.lerp(blend, frame.fov(), event.getFOV()));
        }
    }

    @SubscribeEvent public void hand(RenderHandEvent event) { if (shot()) event.setCanceled(true); }

    @SubscribeEvent
    public void fog(ViewportEvent.ComputeFogColor event) {
        if (!active) return;
        boolean gold = time() < 10;
        event.setRed(gold ? .17f : .29f);
        event.setGreen(gold ? .10f : .019f);
        event.setBlue(gold ? .055f : .034f);
    }

    @SubscribeEvent
    public void post(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !active
                || !enabled("post", true) || shaderFailed || amount("effects", .8f) == 0) return;
        boolean reduced = enabled("reducedFlashing", true);
        float pulse = reduced ? 0 : (float) Math.max(0, 1 - (time() - impact) * 4.6);
        double t = time();
        float silhouette = (float) Mth.clamp(Math.min((t - 9.85) * 3, (12.65 - t) * 4), 0, 1)
                * (reduced ? .77f : 1f);
        float eclipse = (float) (.95 * CinematicShots.ease((t - 32) / .8));
        float grade = shot() ? .95f : .24f;
        float cool = (float) ((1 - CinematicShots.ease((t - 1) / 2.5)) * .73);
        float lens = landmark(t, 6.02, .65) * .23f + landmark(t, 10, .55) * .45f
                + landmark(t, 32, .9) * .21f;
        if (pulse == 0 && silhouette == 0 && eclipse == 0 && !shot()) return;
        var mc = Minecraft.getInstance();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                        ForeverCelestial.id("shaders/post/cinematic.json"));
                width = height = 0;
            }
            if (width != mc.getWindow().getWidth() || height != mc.getWindow().getHeight()) {
                width = mc.getWindow().getWidth();
                height = mc.getWindow().getHeight();
                chain.resize(width, height);
            }
            float strength = amount("effects", .8f);
            chain.setUniform("Grade", grade * strength);
            chain.setUniform("Cool", cool * strength);
            chain.setUniform("Lens", lens * strength);
            chain.setUniform("Pulse", pulse * strength);
            chain.setUniform("Silhouette", silhouette * strength);
            chain.setUniform("Eclipse", eclipse * strength);
            chain.process(event.getPartialTick().getGameTimeDeltaTicks());
        } catch (Exception exception) {
            shaderFailed = true;
            LogUtils.getLogger().error("Celestial post processing unavailable", exception);
        } finally {
            mc.getMainRenderTarget().bindWrite(false);
        }
    }

    private static float landmark(double now, double cue, double duration) {
        return now < cue ? 0 : (float) (1 - CinematicShots.ease((now - cue) / duration));
    }

    @SubscribeEvent
    public void beforeGui(RenderGuiEvent.Pre event) {
        if (shot()) {
            draw(event.getGuiGraphics(), true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void afterGui(RenderGuiEvent.Post event) {
        if (active && !shot()) draw(event.getGuiGraphics(), false);
    }

    private void draw(net.minecraft.client.gui.GuiGraphics gui, boolean cinema) {
        var font = Minecraft.getInstance().font;
        int width = gui.guiWidth();
        int height = gui.guiHeight();
        if (cinema) {
            // Open from black while the outer sanctuary chunks settle.
            if (time() < 1.1) {
                int opacity = (int) (255 * (1 - CinematicShots.ease(time() / 1.1)));
                gui.fill(0, 0, width, height, opacity << 24 | 0x100A12);
            }
            double t = time();
            if (t >= 36.84 && end >= 37.9) {
                int opacity = (int) (255 * CinematicShots.ease((t - 36.84) / Math.max(.1, end - 36.91)));
                gui.fill(0, 0, width, height, opacity << 24 | 0x080810);
            }
            double handoff = t < CinematicShots.FINALE ? CinematicShots.handoff(t) : 0;
            int bar = (int) (height * .095 * (1 - handoff));
            gui.fill(0, 0, width, bar, 0xFF100A12);
            gui.fill(0, height - bar, width, height, 0xFF100A12);
            if (bar >= 12) gui.drawString(font, "F8 Skip camera", 8, height - 12, 0xFFCEB7A2);
        }
        double age = time() - wordAt;
        if (enabled("typography", true) && !word.isEmpty() && age >= 0 && age < .58) {
            float base = cinema ? Math.min(width / 115f, 5.2f) : 1.25f;
            if (cinema) base *= 1 + .18f * (float) Math.exp(-age * 13);
            PoseStack pose = gui.pose();
            pose.pushPose();
            pose.translate(width * (cinema ? .5 : .75), height * (cinema ? .71 : .77), 0);
            if (cinema) pose.mulPose(Axis.ZP.rotationDegrees((word.hashCode() % 7) * (float) Math.exp(-age * 7)));
            pose.scale(base, base, 1);
            int tracking = cinema ? 2 : 0;
            Component[] glyphs = word.codePoints()
                    .mapToObj(cp -> Component.literal(Character.toString(cp)).withStyle(cinema ? DIALOGUE : Style.EMPTY))
                    .toArray(Component[]::new);
            int totalWidth = (glyphs.length - 1) * tracking;
            for (Component glyph : glyphs) totalWidth += font.width(glyph);
            int x = -totalWidth / 2;
            for (int i = 0; i < glyphs.length; i++) {
                Component glyph = glyphs[i];
                double local = age - i * .017;
                if (local >= 0) {
                    int y = (int) Math.round(-8 * Math.exp(-local * 18));
                    int alpha = Mth.clamp((int) ((.58 - age) * 1100), 8, 255);
                    int rgb = form.equals("eclipse") ? 0xEDE9E5 : cinema ? 0xFFE0AE : 0xFFD45D;
                    if (cinema && local < .08 && !enabled("reducedFlashing", true)) {
                        gui.drawString(font, glyph, x + 2, y, alpha << 24 | 0xA61942, false);
                    }
                    gui.drawString(font, glyph, x, y, alpha << 24 | rgb, true);
                }
                x += font.width(glyph) + tracking;
            }
            pose.popPose();
        }
        if (debug) gui.drawString(font, String.format(Locale.ROOT, "Celestial %.3f s / %.2f", time(), end), 8, 20, 0xFFFFFFFF);
    }
}
