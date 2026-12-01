package com.killeffectsx.fx;

import com.killeffectsx.EffectType;
import com.killeffectsx.KillConfig;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * All kill effects. Everything is client-side visuals/sounds built from vanilla particles.
 *
 * Design note: tiny particles (flame, lava, electric spark, plain dust) are nearly invisible from a
 * few blocks away, so every effect leans on big sprites (explosion, smoke, sonic boom, clouds) and
 * big, dense dust, and layers several particle types on top of each other.
 */
public final class Effects {
    private Effects() {}

    private static final int[] PALETTE = {0xFF4040, 0x40FF40, 0x4080FF, 0xFFD700, 0xFF40FF, 0x40FFFF, 0xFF8800};

    public static void spawn(EffectType type, ClientWorld w, double x, double y, double z, double height, Text name) {
        ActiveEffect e = switch (type) {
            case LIGHTNING -> new Lightning(w, x, y, z, height, name);
            case BEACON_LASER -> new BeaconLaser(w, x, y, z, height, name);
            case BAN_HAMMER -> new BanHammer(w, x, y, z, height, name);
            case TNT -> new Tnt(w, x, y, z, height, name);
            case FIREWORKS -> new Fireworks(w, x, y, z, height, name);
            case SOUL_RELEASE -> new SoulRelease(w, x, y, z, height, name);
            case BLOOD_BURST -> new BloodBurst(w, x, y, z, height, name);
            case VOID_SWIRL -> new VoidSwirl(w, x, y, z, height, name);
            case METEOR -> new Meteor(w, x, y, z, height, name);
            case TOTEM_POP -> new TotemPop(w, x, y, z, height, name);
            case NONE -> null;
        };
        if (e != null) Fx.start(e);
    }

    // ------------------------------------------------------------------ helpers

    /** Dust with an explicit opaque alpha byte (safe whether the game reads RGB or ARGB). */
    private static DustParticleEffect dust(int rgb, float scale) {
        return new DustParticleEffect(0xFF000000 | (rgb & 0xFFFFFF), scale);
    }

    private static double[] randomDir() {
        double u = Math.random() * 2 - 1;
        double a = Math.random() * Math.PI * 2;
        double r = Math.sqrt(1 - u * u);
        return new double[]{r * Math.cos(a), u, r * Math.sin(a)};
    }

    private static void burst(ClientWorld w, ParticleEffect p, double x, double y, double z, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double[] d = randomDir();
            Fx.particle(w, p, x, y, z, d[0] * speed, d[1] * speed, d[2] * speed);
        }
    }

    private static void ring(ClientWorld w, ParticleEffect p, double x, double y, double z, double r, int n, double vy) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            Fx.particle(w, p, x + Math.cos(a) * r, y, z + Math.sin(a) * r, Math.cos(a) * 0.15, vy, Math.sin(a) * 0.15);
        }
    }

    private static void line(ClientWorld w, ParticleEffect p, double x1, double y1, double z1,
                             double x2, double y2, double z2, double spacing) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        int steps = Math.max(1, (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) / spacing));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Fx.particle(w, p, x1 + dx * t, y1 + dy * t, z1 + dz * t, 0, 0, 0);
        }
    }

    private static void cube(ClientWorld w, ParticleEffect p, double cx, double cy, double cz, double half) {
        double[] s = {-half, half};
        for (double a = -half; a <= half + 1e-6; a += 0.2) {
            for (double sa : s) {
                for (double sb : s) {
                    Fx.particle(w, p, cx + a, cy + sa, cz + sb, 0, 0, 0);
                    Fx.particle(w, p, cx + sa, cy + a, cz + sb, 0, 0, 0);
                    Fx.particle(w, p, cx + sa, cy + sb, cz + a, 0, 0, 0);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Lightning
    static final class Lightning extends ActiveEffect {
        private double[][] path;
        private double[][][] branches;

        Lightning(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        private void build() {
            int segs = 16;
            double top = y + 34;
            double sx = x + Fx.rnd(3), sz = z + Fx.rnd(3);
            path = new double[segs + 1][3];
            for (int i = 0; i <= segs; i++) {
                double t = i / (double) segs;
                double jitter = (1 - t) * 1.2;
                path[i][0] = i == segs ? x : x + (sx - x) * (1 - t) + Fx.rnd(jitter);
                path[i][1] = top - (top - y) * t;
                path[i][2] = i == segs ? z : z + (sz - z) * (1 - t) + Fx.rnd(jitter);
            }
            branches = new double[4][6][3];
            for (int b = 0; b < branches.length; b++) {
                int k = 3 + (int) (Math.random() * 9);
                double dx = Fx.rnd(1.6), dz = Fx.rnd(1.6);
                double bx = path[k][0], by = path[k][1], bz = path[k][2];
                for (int i = 0; i < 6; i++) {
                    branches[b][i][0] = bx;
                    branches[b][i][1] = by;
                    branches[b][i][2] = bz;
                    bx += dx + Fx.rnd(0.8);
                    by -= 2.2;
                    bz += dz + Fx.rnd(0.8);
                }
            }
        }

        private void strike() {
            DustParticleEffect glow = dust(0xCFE3FF, 1.8f);
            for (int i = 0; i < path.length - 1; i++) {
                double[] a = path[i], b = path[i + 1];
                line(world, ParticleTypes.ELECTRIC_SPARK, a[0], a[1], a[2], b[0], b[1], b[2], 0.2);
                line(world, ParticleTypes.END_ROD, a[0], a[1], a[2], b[0], b[1], b[2], 0.6);
                line(world, glow, a[0], a[1], a[2], b[0], b[1], b[2], 0.45);
            }
            for (double[][] br : branches) {
                for (int i = 0; i < br.length - 1; i++) {
                    line(world, ParticleTypes.ELECTRIC_SPARK, br[i][0], br[i][1], br[i][2],
                            br[i + 1][0], br[i + 1][1], br[i + 1][2], 0.25);
                    line(world, ParticleTypes.END_ROD, br[i][0], br[i][1], br[i][2],
                            br[i + 1][0], br[i + 1][1], br[i + 1][2], 0.9);
                }
            }
            // impact at the bottom of the bolt
            burst(world, ParticleTypes.ELECTRIC_SPARK, x, y + 0.3, z, Fx.count(50), 0.7);
            burst(world, ParticleTypes.END_ROD, x, y + 0.3, z, Fx.count(20), 0.35);
        }

        @Override protected boolean tick() {
            if (path == null) build();
            if (age == 0) {
                Fx.sound(world, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 4f, 0.9f + (float) Math.random() * 0.2f);
                Fx.sound(world, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 3f, 1f);
                Fx.particle(world, ParticleTypes.SONIC_BOOM, x, y + 1.0, z, 0, 0, 0);
                for (int i = 0; i < Fx.count(3); i++) {
                    Fx.particle(world, ParticleTypes.EXPLOSION, x + Fx.rnd(0.8), y + 0.5, z + Fx.rnd(0.8), 0, 0, 0);
                }
                burst(world, ParticleTypes.CLOUD, x, y + 0.5, z, Fx.count(25), 0.3);
                burst(world, ParticleTypes.LARGE_SMOKE, x, y + 0.3, z, Fx.count(10), 0.15);
            }
            // real lightning flickers: strike, pause, strike again
            if (age == 0 || age == 3 || age == 7) strike();
            if (age == 3) Fx.sound(world, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 2f, 1.3f);
            return age >= 9;
        }
    }

    // ------------------------------------------------------------------ Beacon laser
    static final class BeaconLaser extends ActiveEffect {
        static final int DURATION = 70;
        static final double HEIGHT = 48;

        BeaconLaser(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            KillConfig cfg = KillConfig.get();
            if (age == 0) {
                Fx.sound(world, x, y, z, SoundEvents.BLOCK_BEACON_ACTIVATE, 2f, 1.2f);
                Fx.particle(world, ParticleTypes.SONIC_BOOM, x, y + 1.0, z, 0, 0, 0);
                ring(world, ParticleTypes.CLOUD, x, y + 0.2, z, 0.8, Fx.count(24), 0.02);
            }
            if (age % 2 == 0) {
                DustParticleEffect beam = dust(cfg.color(), 2.2f);
                double step = Math.max(0.3, 0.9 / cfg.intensity);
                for (double h = 0; h < HEIGHT; h += step) {
                    Fx.particle(world, beam, x + Fx.rnd(0.1), y + h, z + Fx.rnd(0.1), 0, 0, 0);
                }
            }
            // bright white core
            for (double h = 0; h < HEIGHT; h += 1.2) {
                Fx.particle(world, ParticleTypes.END_ROD, x, y + h + Math.random(), z, 0, 0.02, 0);
            }
            // rotating ring at the base
            double a0 = age * 0.4;
            for (int k = 0; k < 4; k++) {
                double a = a0 + k * Math.PI / 2;
                Fx.particle(world, ParticleTypes.END_ROD, x + Math.cos(a) * 1.3, y + 0.1, z + Math.sin(a) * 1.3, 0, 0.06, 0);
            }
            if (age % 10 == 0) ring(world, ParticleTypes.CLOUD, x, y + 0.2, z, 0.8, Fx.count(12), 0.02);
            if (age == DURATION) Fx.sound(world, x, y, z, SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 1.2f);
            return age >= DURATION;
        }
    }

    // ------------------------------------------------------------------ Ban hammer
    static final class BanHammer extends ActiveEffect {
        static final int FALL = 16;

        BanHammer(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        /** Chunky dust hammer: iron-grey head, wooden handle. */
        private void drawHammer(double base) {
            DustParticleEffect head = dust(0xB4B4C0, 2.4f);
            DustParticleEffect trim = dust(0xFFD700, 2.4f);
            DustParticleEffect handle = dust(0x8B5A2B, 2.0f);
            for (double hx = -1.2; hx <= 1.2; hx += 0.4) {
                for (double hy = 0; hy <= 1.2; hy += 0.4) {
                    for (double hz = -0.6; hz <= 0.6; hz += 0.4) {
                        boolean end = Math.abs(hx) > 1.0;
                        Fx.particle(world, end ? trim : head, x + hx, base + hy, z + hz, 0, 0, 0);
                    }
                }
            }
            for (double hy = 1.2; hy <= 4.8; hy += 0.35) {
                Fx.particle(world, handle, x, base + hy, z, 0, 0, 0);
            }
        }

        @Override protected boolean tick() {
            if (age < FALL) {
                double f = age / (double) FALL;
                // warning shadow on the ground
                if (age % 2 == 0) {
                    ring(world, dust(0x202020, 2.0f), x, y + 0.1, z, 1.6 - f * 0.6, 16, 0);
                    drawHammer(y + 10 * (1 - f * f));
                }
            } else {
                if (age == FALL) {
                    Fx.sound(world, x, y, z, SoundEvents.BLOCK_ANVIL_LAND, 3f, 0.5f);
                    Fx.sound(world, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE, 2f, 1.1f);
                    drawHammer(y);
                    Fx.particle(world, ParticleTypes.SONIC_BOOM, x, y + 1.0, z, 0, 0, 0);
                    for (int i = 0; i < Fx.count(5); i++) {
                        Fx.particle(world, ParticleTypes.EXPLOSION, x + Fx.rnd(1.2), y + 0.4, z + Fx.rnd(1.2), 0, 0, 0);
                    }
                    burst(world, ParticleTypes.CRIT, x, y + 0.4, z, Fx.count(60), 0.9);
                    burst(world, ParticleTypes.ENCHANTED_HIT, x, y + 0.6, z, Fx.count(40), 0.7);
                    burst(world, ParticleTypes.LARGE_SMOKE, x, y + 0.3, z, Fx.count(15), 0.2);
                    announce();
                }
                double r = (age - FALL) * 0.9 + 0.6;
                ring(world, ParticleTypes.CLOUD, x, y + 0.15, z, r, Fx.count(24), 0.02);
            }
            return age >= FALL + 6;
        }

        private void announce() {
            if (!KillConfig.get().banMessage) return;
            ClientPlayerEntity p = MinecraftClient.getInstance().player;
            if (p == null) return;
            Text msg = Text.empty()
                    .append(Text.literal("[BANNED] ").formatted(Formatting.RED, Formatting.BOLD))
                    .append(targetName.copy().formatted(Formatting.YELLOW))
                    .append(Text.literal(" was struck by the ban hammer of ").formatted(Formatting.GRAY))
                    .append(p.getName().copy().formatted(Formatting.AQUA));
            p.sendMessage(msg, false);
        }
    }

    // ------------------------------------------------------------------ TNT
    static final class Tnt extends ActiveEffect {
        static final int FUSE = 24;

        Tnt(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            if (age == 0) Fx.sound(world, x, y, z, SoundEvents.ENTITY_TNT_PRIMED, 1.5f, 1f);
            if (age < FUSE) {
                // blink: red block outline, white flash every 6 ticks
                if (age % 6 == 0) {
                    boolean flash = (age / 6) % 2 == 1;
                    cube(world, dust(flash ? 0xFFFFFF : 0xDD2222, 1.6f), x, y + 0.5, z, 0.5);
                }
                Fx.particle(world, ParticleTypes.LARGE_SMOKE, x, y + 1.2, z, 0, 0.05, 0);
                for (int i = 0; i < 2; i++) {
                    Fx.particle(world, ParticleTypes.FLAME, x + Fx.rnd(0.1), y + 1.1, z + Fx.rnd(0.1), 0, 0.04, 0);
                }
                if (age % 6 == 3) burst(world, ParticleTypes.CLOUD, x, y + 0.5, z, 6, 0.08);
            } else if (age == FUSE) {
                Fx.sound(world, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE, 3f, 0.9f);
                Fx.particle(world, ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 0, 0, 0);
                Fx.particle(world, ParticleTypes.SONIC_BOOM, x, y + 1.0, z, 0, 0, 0);
                for (int i = 0; i < Fx.count(8); i++) {
                    Fx.particle(world, ParticleTypes.EXPLOSION, x + Fx.rnd(1.5), y + 0.5 + Fx.rnd(1), z + Fx.rnd(1.5), 0, 0, 0);
                }
                burst(world, ParticleTypes.LARGE_SMOKE, x, y + 0.5, z, Fx.count(30), 0.4);
                burst(world, ParticleTypes.FLAME, x, y + 0.5, z, Fx.count(50), 0.5);
                burst(world, dust(0xFF8800, 3.0f), x, y + 0.5, z, Fx.count(30), 0.6);
            }
            return age >= FUSE + 1;
        }
    }

    // ------------------------------------------------------------------ Fireworks
    static final class Fireworks extends ActiveEffect {
        Fireworks(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        private void burst(double cy, int fireworkCount, int rodCount, int dustCount, double speed) {
            Effects.burst(world, ParticleTypes.FIREWORK, x, cy, z, Fx.count(fireworkCount), speed);
            Effects.burst(world, ParticleTypes.END_ROD, x, cy, z, Fx.count(rodCount), speed * 0.6);
            for (int i = 0; i < Fx.count(dustCount); i++) {
                double[] d = randomDir();
                int c = PALETTE[(int) (Math.random() * PALETTE.length)];
                Fx.particle(world, dust(c, 2.6f), x, cy, z, d[0] * speed * 1.5, d[1] * speed * 1.5, d[2] * speed * 1.5);
            }
            Effects.burst(world, ParticleTypes.CLOUD, x, cy, z, Fx.count(10), speed * 0.4);
        }

        @Override protected boolean tick() {
            if (age == 0) Fx.sound(world, x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 2f, 1f);
            if (age < 7) {
                double py = y + age * 0.9;
                Fx.particle(world, ParticleTypes.FIREWORK, x, py, z, 0, -0.03, 0);
                Fx.particle(world, ParticleTypes.END_ROD, x, py, z, Fx.rnd(0.03), -0.05, Fx.rnd(0.03));
                Fx.particle(world, ParticleTypes.LARGE_SMOKE, x, py, z, 0, 0, 0);
            } else if (age == 7) {
                double cy = y + 6.5;
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 3f, 1f);
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 3f, 1f);
                Fx.particle(world, ParticleTypes.EXPLOSION, x, cy, z, 0, 0, 0);
                burst(cy, 90, 40, 70, 0.45);
            } else if (age == 10) {
                burst(y + 6.5, 40, 20, 30, 0.25);
            }
            return age >= 11;
        }
    }

    // ------------------------------------------------------------------ Soul release
    static final class SoulRelease extends ActiveEffect {
        static final int DURATION = 50;

        SoulRelease(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            if (age == 0) {
                Fx.sound(world, x, y, z, SoundEvents.PARTICLE_SOUL_ESCAPE, 2f, 1f);
                burst(world, ParticleTypes.SCULK_SOUL, x, y + height * 0.5, z, Fx.count(14), 0.12);
                ring(world, ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.1, z, 0.8, Fx.count(16), 0.03);
            }
            double ang = age * 0.35;
            double r = 0.8 * (1 - age / 60.0);
            double yy = y + 0.2 + age * 0.09;
            DustParticleEffect glow = dust(0x40E0FF, 2.0f);
            for (int k = 0; k < 2; k++) {
                double a = ang + k * Math.PI;
                double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
                Fx.particle(world, ParticleTypes.SCULK_SOUL, px, yy, pz, 0, 0.03, 0);
                Fx.particle(world, ParticleTypes.SOUL, px, yy, pz, 0, 0.02, 0);
                Fx.particle(world, ParticleTypes.SOUL_FIRE_FLAME, px, yy, pz, 0, 0.01, 0);
                if (age % 2 == 0) Fx.particle(world, glow, px, yy, pz, 0, 0, 0);
            }
            Fx.particle(world, ParticleTypes.SCULK_SOUL, x, yy, z, 0, 0.04, 0);
            if (age == DURATION - 1) {
                burst(world, ParticleTypes.SCULK_SOUL, x, yy, z, Fx.count(20), 0.15);
                burst(world, ParticleTypes.POOF, x, yy, z, Fx.count(10), 0.1);
            }
            return age >= DURATION;
        }
    }

    // ------------------------------------------------------------------ Blood burst
    static final class BloodBurst extends ActiveEffect {
        BloodBurst(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            double cy = y + Math.max(height, 1.0) * 0.6;
            BlockStateParticleEffect shards =
                    new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.getDefaultState());
            DustParticleEffect blood = dust(0xB00000, 3.0f);
            if (age == 0) {
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.5f, 0.7f);
                for (int i = 0; i < Fx.count(80); i++) {
                    Fx.particle(world, shards, x, cy, z, Fx.rnd(0.5), Math.random() * 0.5, Fx.rnd(0.5));
                }
                burst(world, blood, x, cy, z, Fx.count(35), 0.6);
                for (int i = 0; i < Fx.count(10); i++) {
                    Fx.particle(world, ParticleTypes.DAMAGE_INDICATOR, x + Fx.rnd(0.4), cy, z + Fx.rnd(0.4), Fx.rnd(0.2), 0.1, Fx.rnd(0.2));
                }
                burst(world, ParticleTypes.CRIT, x, cy, z, Fx.count(25), 0.5);
            } else if (age < 8) {
                for (int i = 0; i < Fx.count(14); i++) {
                    Fx.particle(world, shards, x + Fx.rnd(0.6), cy + Fx.rnd(0.5), z + Fx.rnd(0.6), 0, -0.1, 0);
                }
                for (int i = 0; i < Fx.count(4); i++) {
                    Fx.particle(world, blood, x + Fx.rnd(0.5), cy + Fx.rnd(0.4), z + Fx.rnd(0.5), 0, -0.2, 0);
                }
            }
            return age >= 9;
        }
    }

    // ------------------------------------------------------------------ Void implosion
    static final class VoidSwirl extends ActiveEffect {
        static final int DURATION = 30;

        VoidSwirl(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            double cy = y + Math.max(height, 1.0) * 0.5;
            DustParticleEffect violet = dust(0x8A2BE2, 2.4f);
            if (age == 0) Fx.sound(world, x, cy, z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
            if (age < DURATION) {
                double r = 3.2 * (1 - age / (double) DURATION) + 0.3;
                for (int k = 0; k < Fx.count(8); k++) {
                    double a = Math.random() * Math.PI * 2 + age * 0.5;
                    double ox = Math.cos(a) * r, oz = Math.sin(a) * r;
                    Fx.particle(world, ParticleTypes.PORTAL, x, cy, z, ox * 0.6, Fx.rnd(0.5), oz * 0.6);
                    Fx.particle(world, ParticleTypes.REVERSE_PORTAL, x + ox, cy + Fx.rnd(0.6), z + oz, 0, 0, 0);
                }
                if (age % 2 == 0) {
                    ring(world, violet, x, cy, z, r, 14, 0);
                }
                Fx.particle(world, ParticleTypes.END_ROD, x, cy, z, 0, 0, 0);
            } else if (age == DURATION) {
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 2f, 0.6f);
                Fx.particle(world, ParticleTypes.SONIC_BOOM, x, cy, z, 0, 0, 0);
                burst(world, ParticleTypes.END_ROD, x, cy, z, Fx.count(50), 0.6);
                burst(world, ParticleTypes.PORTAL, x, cy, z, Fx.count(80), 1.5);
                burst(world, violet, x, cy, z, Fx.count(40), 0.7);
                burst(world, ParticleTypes.POOF, x, cy, z, Fx.count(12), 0.2);
            }
            return age >= DURATION + 1;
        }
    }

    // ------------------------------------------------------------------ Meteor
    static final class Meteor extends ActiveEffect {
        static final int FLIGHT = 18;

        Meteor(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        private void trail(double t) {
            double mx = x + 12 * (1 - t), my = y + 30 * (1 - t), mz = z + 8 * (1 - t);
            DustParticleEffect core = dust(0xFF6A00, 4.0f);
            DustParticleEffect hot = dust(0xFFE040, 3.0f);
            for (int i = 0; i < 3; i++) {
                Fx.particle(world, core, mx + Fx.rnd(0.5), my + Fx.rnd(0.5), mz + Fx.rnd(0.5), 0, 0, 0);
                Fx.particle(world, hot, mx + Fx.rnd(0.3), my + Fx.rnd(0.3), mz + Fx.rnd(0.3), 0, 0, 0);
            }
            for (int i = 0; i < 5; i++) {
                Fx.particle(world, ParticleTypes.FLAME, mx + Fx.rnd(0.6), my + Fx.rnd(0.6), mz + Fx.rnd(0.6), 0.2, 0.3, 0.1);
            }
            for (int i = 0; i < 2; i++) {
                Fx.particle(world, ParticleTypes.LARGE_SMOKE, mx + Fx.rnd(0.5), my + Fx.rnd(0.5), mz + Fx.rnd(0.5), 0, 0.05, 0);
            }
            Fx.particle(world, ParticleTypes.LAVA, mx, my, mz, 0, 0, 0);
        }

        @Override protected boolean tick() {
            if (age == 0) Fx.sound(world, x, y, z, SoundEvents.ENTITY_BLAZE_SHOOT, 2f, 0.5f);
            if (age < FLIGHT) {
                trail(age / (double) FLIGHT);
                trail((age + 0.5) / FLIGHT);
            } else if (age == FLIGHT) {
                Fx.sound(world, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE, 3f, 0.7f);
                Fx.particle(world, ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 0, 0, 0);
                Fx.particle(world, ParticleTypes.SONIC_BOOM, x, y + 1.0, z, 0, 0, 0);
                for (int i = 0; i < Fx.count(6); i++) {
                    Fx.particle(world, ParticleTypes.EXPLOSION, x + Fx.rnd(1.5), y + 0.5, z + Fx.rnd(1.5), 0, 0, 0);
                }
                burst(world, ParticleTypes.FLAME, x, y + 0.4, z, Fx.count(80), 0.6);
                burst(world, dust(0xFF6A00, 4.0f), x, y + 0.4, z, Fx.count(40), 0.7);
                burst(world, ParticleTypes.LAVA, x, y + 0.5, z, Fx.count(20), 0.5);
                burst(world, ParticleTypes.LARGE_SMOKE, x, y + 0.5, z, Fx.count(30), 0.4);
            }
            return age >= FLIGHT + 1;
        }
    }

    // ------------------------------------------------------------------ Totem pop
    static final class TotemPop extends ActiveEffect {
        TotemPop(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            double cy = y + Math.max(height, 1.0) * 0.5;
            if (age == 0) {
                Fx.sound(world, x, cy, z, SoundEvents.ITEM_TOTEM_USE, 1.5f, 1f);
                for (int i = 0; i < Fx.count(70); i++) {
                    Fx.particle(world, ParticleTypes.TOTEM_OF_UNDYING, x, cy, z, Fx.rnd(0.6), Fx.rnd(0.5) + 0.3, Fx.rnd(0.6));
                }
                burst(world, dust(0xFFD700, 2.6f), x, cy, z, Fx.count(30), 0.5);
                burst(world, ParticleTypes.END_ROD, x, cy, z, Fx.count(20), 0.3);
            } else if (age == 4) {
                for (int i = 0; i < Fx.count(35); i++) {
                    Fx.particle(world, ParticleTypes.TOTEM_OF_UNDYING, x, cy, z, Fx.rnd(0.4), Fx.rnd(0.4) + 0.4, Fx.rnd(0.4));
                }
            }
            return age >= 5;
        }
    }
}
