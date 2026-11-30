package dev.forever.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class CelestialRenderer extends EntityRenderer<ForeverCelestial.Celestial> {
    private static final ResourceLocation ARMOR = ForeverCelestial.id("textures/entity/armor.png");
    private static final int ARMOR_SLOT = 0, GOLD = 1, RED = 2, IVORY = 3;
    private record Point(float x, float y, float z) {
        Point behind(float depth) { return new Point(x, y, z + depth); }
    }

    CelestialRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .65f;
    }

    @Override public ResourceLocation getTextureLocation(ForeverCelestial.Celestial entity) { return ARMOR; }

    @Override
    public void render(ForeverCelestial.Celestial entity, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        double time = CinematicClient.time();
        double strike = time - CinematicClient.impact;
        double windup = time - CinematicClient.attackAt;
        boolean eclipse = CinematicClient.form.equals("eclipse");
        boolean armed = !CinematicClient.form.isEmpty();
        boolean wings = eclipse || time >= 10;
        boolean stencil = time >= 10 && time < 12.4;
        int glow = eclipse ? IVORY : RED;
        light = stencil ? 0 : light;
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(ARMOR));
        pose.pushPose();
        // The corona belongs to the sanctuary, including when the boss lunges.
        pose.pushPose();
        pose.translate(-Mth.lerp(partial, entity.xOld, entity.getX()),
                Sanctuary.FLOOR + 8.7 - Mth.lerp(partial, entity.yOld, entity.getY()),
                -27.5 - Mth.lerp(partial, entity.zOld, entity.getZ()));
        corona(out, pose, time, eclipse);
        pose.popPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        if (windup >= 0 && windup < 1.5 && CinematicClient.impact < CinematicClient.attackAt) {
            switch (CinematicClient.attack) {
                case "sweep" -> groundArc(out, pose, 6, .085f, -Math.PI / 2, Math.PI / 2, GOLD);
                case "ring" -> groundArc(out, pose, 2.8f, .085f, 0, Math.PI * 2, GOLD);
                case "lunge" -> {
                    for (int side : new int[]{-1, 1}) {
                        float x = side * 1.7f;
                        box(out, pose, LightTexture.FULL_BRIGHT, GOLD, x-.045f, .05f, 0,
                                x+.045f, .073f, 17);
                    }
                }
            }
        }
        if (CinematicClient.attack.equals("ring") && strike > 0 && strike < 21.0 / 13) {
            float radius = (float) (strike * 13);
            groundArc(out, pose, radius, .23f, 0, Math.PI * 2, glow);
            groundArc(out, pose, Math.max(0, radius - .24f), .07f, 0, Math.PI * 2, IVORY);
            for (int i = 0; i < 32 && radius > 1.1f; i++) {
                double angle = i * Math.PI / 16;
                Point base = groundPoint(radius - .25f, angle);
                Point tip = p(base.x * 1.025f, .14f + (i % 4) * .11f, base.z * 1.025f);
                face(out, pose, LightTexture.FULL_BRIGHT, glow,
                        groundPoint(radius - .68f, angle - .021), base, tip, tip);
            }
        }
        double ascent = eclipse ? ease((time - 32) / 1.5) : 0;
        pose.translate(0, .14 + Math.sin(time * 2.3) * .10 + ascent * .86, 0);

        // Articulated blackened plate, with a narrow waist and outward-canted pauldrons.
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * .23, 1.43, 0);
            pose.mulPose(Axis.XP.rotationDegrees((float) Math.sin(time * 2.0 + side) * 5));
            box(out, pose, light, ARMOR_SLOT, -.16f, -.69f, -.16f, .16f, .02f, .17f);
            box(out, pose, light, GOLD, -.18f, -.42f, .165f, .18f, -.37f, .217f);
            pose.translate(0, -.67, .01);
            pose.mulPose(Axis.XP.rotationDegrees(-9 + side * 3));
            box(out, pose, light, ARMOR_SLOT, -.133f, -.62f, -.16f, .133f, .01f, .18f);
            box(out, pose, light, ARMOR_SLOT, -.161f, -.65f, -.155f, .161f, -.49f, .29f);
            pose.popPose();
        }
        box(out, pose, light, ARMOR_SLOT, -.35f, 1.32f, -.24f, .35f, 1.71f, .24f);
        blade(out, pose, light, ARMOR_SLOT, p(-.63f, 2.45f, .28f), p(.63f, 2.45f, .28f),
                p(.25f, 1.63f, .20f), p(-.25f, 1.63f, .20f), -.55f);
        blade(out, pose, light, GOLD, p(-.47f, 2.39f, .30f), p(.47f, 2.39f, .30f),
                p(.04f, 1.97f, .29f), p(-.04f, 1.97f, .29f), -.03f);
        for (int side : new int[]{-1, 1}) {
            for (int rib = 0; rib < 3; rib++) {
                float y = 2.23f - rib * .15f;
                float outer = side * (.44f - rib * .054f);
                blade(out, pose, light, GOLD, p(side * .12f,y,.31f), p(outer,y+.12f,.32f),
                        p(outer,y+.067f,.33f), p(side * .12f,y-.052f,.33f), -.026f);
            }
        }
        blade(out, pose, LightTexture.FULL_BRIGHT, glow, p(0,2.42f,.37f), p(.092f,2.23f,.38f),
                p(0,2.01f,.37f), p(-.092f,2.23f,.38f), -.046f);

        pose.pushPose();
        pose.translate(0, 2.47, 0);
        pose.mulPose(Axis.XP.rotationDegrees((float) Math.sin(time * 1.28) * 5));
        box(out, pose, light, ARMOR_SLOT, -.255f, 0, -.24f, .255f, .62f, .23f);
        blade(out, pose, light, GOLD, p(-.25f, .60f, .245f), p(.25f, .60f, .245f),
                p(.16f, .23f, .34f), p(-.16f, .23f, .34f), -.09f);
        for (int side : new int[]{-1, 1}) {
            blade(out, pose, light, GOLD, p(side * .10f,.54f,.34f), p(side * .24f,.76f,.19f),
                    p(side * .32f,.71f,.14f), p(side * .24f,.44f,.29f), -.14f);
        }
        box(out, pose, LightTexture.FULL_BRIGHT, glow, -.214f, .355f, .333f, -.055f, .388f, .351f);
        box(out, pose, LightTexture.FULL_BRIGHT, glow, .055f, .355f, .333f, .214f, .388f, .351f);
        pose.popPose();

        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * .65, 2.35, 0);
            float swing = side == -1 ? (float) (windup >= 0 && windup < 1.5 ? -59 * windup / 1.5
                    : strike >= 0 && strike < .58 ? 105 * Math.exp(-strike * 6) : -13) : -6;
            pose.mulPose(Axis.ZP.rotationDegrees(side * 21 + (side == -1 && strike >= 0 && strike < .48
                    ? (float) (-105 * Math.exp(-strike * 5)) : 0)));
            pose.mulPose(Axis.XP.rotationDegrees(swing));
            blade(out, pose, light, ARMOR_SLOT, p(-.26f,.02f,.24f), p(.26f,.26f,.24f),
                    p(.29f,-.28f,.24f), p(-.24f,-.37f,.24f), -.5f);
            box(out, pose, light, GOLD, -.22f, -.31f, -.2f, .22f, -.25f, .25f);
            box(out, pose, light, ARMOR_SLOT, -.135f, -.92f, -.16f, .135f, -.22f, .16f);
            if (armed && side == -1) {
                pose.translate(0, -.86, .06);
                pose.mulPose(Axis.ZP.rotationDegrees(-35));
                box(out, pose, light, GOLD, -.31f, -.16f, -.10f, .31f, -.06f, .10f);
                blade(out, pose, LightTexture.FULL_BRIGHT, glow, p(-.245f,-.17f,.08f),
                        p(.235f,-.17f,.08f), p(.12f,-1.53f,.08f), p(0,-1.94f,.08f), -.15f);
                blade(out, pose, LightTexture.FULL_BRIGHT, IVORY, p(-.045f,-.20f,.086f),
                        p(.065f,-.20f,.086f), p(.05f,-1.35f,.086f), p(0,-1.78f,.086f), -.017f);
            }
            pose.popPose();

            pose.pushPose();
            pose.translate(side * .41, 2.31, -.26);
            double unfold = wings ? ease((time - 10) / .72) : 0;
            unfold += ascent * .28;
            pose.mulPose(Axis.YP.rotationDegrees((float) (side * (64 - unfold * 53 + 7 * Math.sin(time * 4)))));
            pose.mulPose(Axis.ZP.rotationDegrees((float) (side * (-44 + unfold * 60))));
            for (int feather = 0; feather < 7; feather++) {
                float x = side * (.15f + .155f * feather);
                float y = .77f - feather * .235f;
                float tip = side * (3.32f - feather * .18f);
                float needle = .72f - feather * .09f;
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees((float) (side * (feather - 3)
                        * (2.6 + Math.sin(time * 2.1 - feather * .37) * 1.4))));
                blade(out, pose, stencil ? 0 : light, ARMOR_SLOT,
                        p(x,y,.09f), p(side * 1.36f,y+.34f,.035f),
                        p(tip,y+needle,-.035f), p(side * 1.22f,y-.22f,-.055f), -.1f);
                blade(out, pose, LightTexture.FULL_BRIGHT, glow,
                        p(x,y+.019f,.105f), p(side * 1.34f,y+.32f,.06f),
                        p(tip,y+needle,-.029f), p(side * 1.31f,y+.27f,.06f), -.018f);
                blade(out, pose, light, GOLD, p(x,y,.12f), p(side * 1.06f,y+.23f,.11f),
                        p(side * 1.31f,y+.19f,.083f), p(side * .42f,y-.13f,.11f), -.025f);
                pose.popPose();
            }
            pose.popPose();
        }

        pose.pushPose();
        pose.translate(0, 3.23, -.15);
        pose.mulPose(Axis.ZP.rotationDegrees((float) (time * 21)));
        for (int i : new int[]{0, 1, 2, 4, 5, 7, 8, 9}) {
            double a = i * Math.PI / 5;
            double b = a + .45;
            blade(out, pose, LightTexture.FULL_BRIGHT, eclipse ? IVORY : GOLD,
                    ring(.68f,a), ring(.68f,b), ring(.59f,b), ring(.59f,a), -.085f);
        }
        pose.popPose();

        if (strike >= 0 && strike < .42 && CinematicClient.attack.equals("sweep")) {
            pose.translate(0, 1.66, .33);
            pose.mulPose(Axis.ZP.rotationDegrees(-19));
            double start = -1.4 + strike * 4;
            for (int i = 0; i < 15; i++) {
                double a = start + i * .15;
                double b = a + .15;
                float radius = (float) (2.1 + strike * 3);
                float thickness = (float) (.43 * Math.sin(Math.PI * (i + .5) / 15) * (1 - strike / .42));
                face(out, pose, LightTexture.FULL_BRIGHT, glow,
                        sweep(radius,a), sweep(radius,b), sweep(radius-thickness,b), sweep(radius-thickness,a));
                face(out, pose, LightTexture.FULL_BRIGHT, IVORY,
                        sweep(radius+.035f,a), sweep(radius+.035f,b), sweep(radius,b), sweep(radius,a));
            }
        }
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    private static double ease(double progress) {
        double x = Mth.clamp(progress, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static void corona(VertexConsumer out, PoseStack pose, double time, boolean eclipse) {
        int material = eclipse ? IVORY : GOLD;
        int full = LightTexture.FULL_BRIGHT;
        float radius = 5.85f;
        for (int i = 0; i < 72; i++) {
            double a = i * Math.PI / 36;
            double b = a + Math.PI / 36;
            face(out, pose, 0, ARMOR_SLOT, p(0,0,0), ring(radius,a), ring(radius,b), ring(radius,b));
            float width = .11f + (float) (.13 * Math.pow(Math.max(0, Math.cos(a - time * .18)), 5));
            face(out, pose, full, material, ring(radius,a), ring(radius,b),
                    ring(radius-width,b), ring(radius-width,a));
            if ((i / 5) % 3 != 1) {
                face(out, pose, full, eclipse ? GOLD : RED, ring(radius+.40f,a), ring(radius+.40f,b),
                        ring(radius+.349f,b), ring(radius+.349f,a));
            }
        }
        for (int i = 0; i < 18; i++) {
            double a = i * Math.PI / 9 + time * (eclipse ? -.17 : .075);
            float outer = radius + .65f + (i % 3) * .47f;
            double span = .018 + (i % 3) * .012;
            face(out, pose, full, material, ring(outer,a-span), ring(outer+.52f,a),
                    ring(outer,a+span), ring(outer-.25f,a));
        }
    }

    private static Point p(float x, float y, float z) { return new Point(x, y, z); }

    private static Point ring(float radius, double a) {
        return p((float) (radius * Math.cos(a)), (float) (radius * Math.sin(a)), 0);
    }

    private static void groundArc(VertexConsumer out, PoseStack pose, float radius, float width,
                                  double from, double to, int material) {
        int segments = (int) Math.ceil((to - from) * 14);
        for (int i = 0; i < segments; i++) {
            double a = from + (to - from) * i / segments;
            double b = from + (to - from) * (i + 1) / segments;
            face(out, pose, LightTexture.FULL_BRIGHT, material,
                    groundPoint(radius,a), groundPoint(radius,b),
                    groundPoint(Math.max(0,radius-width),b), groundPoint(Math.max(0,radius-width),a));
        }
    }

    private static Point groundPoint(float radius, double angle) {
        return p((float) (radius * Math.sin(angle)), .065f, (float) (radius * Math.cos(angle)));
    }

    private static Point sweep(float radius, double a) {
        return p((float) (radius * Math.sin(a)), 0, (float) (radius * Math.cos(a)));
    }

    private static void box(VertexConsumer out, PoseStack pose, int light, int material,
                            float x, float y, float z, float x2, float y2, float z2) {
        blade(out, pose, light, material, p(x,y,z2), p(x2,y,z2), p(x2,y2,z2), p(x,y2,z2), z-z2);
    }

    private static void blade(VertexConsumer out, PoseStack pose, int light, int material,
                              Point a, Point b, Point c, Point d, float depth) {
        Point e = a.behind(depth), f = b.behind(depth), g = c.behind(depth), h = d.behind(depth);
        face(out, pose, light, material, a,b,c,d);
        face(out, pose, light, material, h,g,f,e);
        face(out, pose, light, material, e,f,b,a);
        face(out, pose, light, material, b,f,g,c);
        face(out, pose, light, material, c,g,h,d);
        face(out, pose, light, material, d,h,e,a);
    }

    private static void face(VertexConsumer out, PoseStack pose, int light, int material, Point a, Point b, Point c, Point d) {
        Vector3f normal = new Vector3f(b.x-a.x, b.y-a.y, b.z-a.z)
                .cross(new Vector3f(c.x-a.x, c.y-a.y, c.z-a.z));
        if (normal.lengthSquared() < 1e-10f) return;
        normal.normalize();
        float u = (.5f + material * 8) / 32;
        var matrix = pose.last();
        vertex(out,matrix,light,a,u,.02f,normal);
        vertex(out,matrix,light,b,u+.22f,.02f,normal);
        vertex(out,matrix,light,c,u+.22f,.98f,normal);
        vertex(out,matrix,light,d,u,.98f,normal);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose matrix, int light, Point p, float u, float v, Vector3f n) {
        out.addVertex(matrix, p.x, p.y, p.z).setColor(-1).setUv(u,v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix,n.x,n.y,n.z);
    }
}
