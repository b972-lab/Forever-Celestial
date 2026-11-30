package dev.forever.celestial;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class CinematicShots {
    static final double HANDOFF_START = 9.95;
    static final double HANDOFF_END = 10.58;
    static final double FINALE = 32;

    record Frame(Vec3 eye, Vec3 target, double fov, double roll) {}

    static Frame at(double time) {
        if (time < 1.82) {
            return shot(time / 1.82, -5.3, 3.8, 15.2, -3.8, 2.2, 11.2,
                    0, 3.9, 54, 50, -3);
        }
        if (time < 3.65) {
            return shot((time - 1.82) / 1.83, -.95, 2.24, 3.55, -.58, 2.32, 2.68,
                    -.11, 2.77, 33, 32, 2.4);
        }
        if (time < 5.90) {
            return shot((time - 3.65) / 2.25, -1.6, 1.23, 5.05, 1.0, 1.48, 5.1,
                    0, 2.12, 43, 39, -2);
        }
        if (time < 7.4) {
            return shot((time - 5.90) / 1.50, -2.6, 1.85, 3.65, -1.95, 1.15, 3.85,
                    -.67, 1.43, 35, 43, -6);
        }
        if (time < FINALE) {
            return shot((time - 7.4) / 2.55, 3.1, 1.5, 6.8, .6, 1.75, 10.4,
                    0, 2.4, 44, 53, 4.3);
        }
        if (time < 34) {
            return shot((time - FINALE) / 2, 3.85, 1.18, 5.1, 2.4, 1.42, 5.3,
                    0, 3.0, 39, 40, -4);
        }
        return shot((time - 34) / 3.75, -.4, 2.98, 5.8, -.05, 5.9, 13.5,
                0, 3.15, 39, 56, 1);
    }

    static double handoff(double time) {
        return ease((time - HANDOFF_START) / (HANDOFF_END - HANDOFF_START));
    }

    static double ease(double progress) {
        double t = Mth.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Frame shot(double progress, double x, double y, double z, double endX, double endY,
                              double endZ, double targetX, double targetY, double fov, double endFov, double roll) {
        double t = ease(progress);
        Vec3 eye = new Vec3(Mth.lerp(t, x, endX), Sanctuary.FLOOR + Mth.lerp(t, y, endY), Mth.lerp(t, z, endZ));
        return new Frame(eye, new Vec3(targetX, Sanctuary.FLOOR + targetY, 0), Mth.lerp(t, fov, endFov),
                roll * (1 - .64 * t));
    }

    private CinematicShots() {}
}
