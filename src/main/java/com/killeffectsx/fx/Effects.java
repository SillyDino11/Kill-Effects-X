package com.killeffectsx.fx;

import com.killeffectsx.EffectType;
import com.killeffectsx.KillConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** All kill effects. Everything is client-side visuals/sounds built from vanilla particles. */
public final class Effects {
    private Effects() {}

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

    private static DustParticleEffect dust(int rgb, float scale) {
        return new DustParticleEffect(rgb, scale);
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
        for (double a = -half; a <= half + 1e-6; a += 0.25) {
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
        Lightning(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            if (age == 0) {
                Fx.sound(world, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 4f, 0.9f + (float) Math.random() * 0.2f);
                Fx.sound(world, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 2f, 1f);
                for (int i = 0; i < Fx.count(40); i++) {
                    Fx.particle(world, ParticleTypes.ELECTRIC_SPARK, x, y + 0.2, z, Fx.rnd(0.6), Math.random() * 0.5, Fx.rnd(0.6));
                }
                for (int i = 0; i < Fx.count(12); i++) {
                    Fx.particle(world, ParticleTypes.LARGE_SMOKE, x, y + 0.2, z, Fx.rnd(0.2), Math.random() * 0.15, Fx.rnd(0.2));
                }
            }
            if (age < 3) {
                double top = y + 30;
                int segs = 14;
                double px = x, py = top, pz = z;
                for (int i = 1; i <= segs; i++) {
                    double t = i / (double) segs;
                    double nx = i == segs ? x : x + Fx.rnd(1.3) * (1 - t);
                    double nz = i == segs ? z : z + Fx.rnd(1.3) * (1 - t);
                    double ny = top - (top - y) * t;
                    line(world, ParticleTypes.END_ROD, px, py, pz, nx, ny, nz, 0.45);
                    line(world, ParticleTypes.ELECTRIC_SPARK, px, py, pz, nx, ny, nz, 0.9);
                    px = nx; py = ny; pz = nz;
                }
            }
            return age >= 4;
        }
    }

    // ------------------------------------------------------------------ Beacon laser
    static final class BeaconLaser extends ActiveEffect {
        static final int DURATION = 70;

        BeaconLaser(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            KillConfig cfg = KillConfig.get();
            if (age == 0) Fx.sound(world, x, y, z, SoundEvents.BLOCK_BEACON_ACTIVATE, 2f, 1.2f);
            DustParticleEffect beam = dust(cfg.color(), 1.6f);
            double step = Math.max(0.25, 0.7 / cfg.intensity);
            for (double h = 0; h < 70; h += step) {
                Fx.particle(world, beam, x + Fx.rnd(0.12), y + h, z + Fx.rnd(0.12), 0, 0, 0);
            }
            for (double h = 0; h < 70; h += 1.0) {
                Fx.particle(world, ParticleTypes.END_ROD, x, y + h, z, 0, 0, 0);
            }
            double a0 = age * 0.4;
            for (int k = 0; k < 4; k++) {
                double a = a0 + k * Math.PI / 2;
                Fx.particle(world, ParticleTypes.END_ROD, x + Math.cos(a) * 1.2, y + 0.1, z + Math.sin(a) * 1.2, 0, 0.05, 0);
            }
            if (age == DURATION) Fx.sound(world, x, y, z, SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 1.2f);
            return age >= DURATION;
        }
    }

    // ------------------------------------------------------------------ Ban hammer
    static final class BanHammer extends ActiveEffect {
        static final int FALL = 14;

        BanHammer(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        private void drawHammer(double base) {
            DustParticleEffect head = dust(0x9A9A9A, 1.3f);
            DustParticleEffect handle = dust(0x8B5A2B, 1.1f);
            DustParticleEffect gold = dust(0xFFD700, 1.0f);
            for (double hx = -0.9; hx <= 0.9; hx += 0.3) {
                for (double hy = 0; hy <= 0.8; hy += 0.27) {
                    for (double hz = -0.4; hz <= 0.4; hz += 0.4) {
                        Fx.particle(world, head, x + hx, base + hy, z + hz, 0, 0, 0);
                    }
                }
            }
            Fx.particle(world, gold, x - 0.9, base + 0.4, z, 0, 0, 0);
            Fx.particle(world, gold, x + 0.9, base + 0.4, z, 0, 0, 0);
            for (double hy = 0.8; hy <= 3.4; hy += 0.25) {
                Fx.particle(world, handle, x, base + hy, z, 0, 0, 0);
            }
        }

        @Override protected boolean tick() {
            if (age < FALL) {
                double f = age / (double) FALL;
                drawHammer(y + 9 * (1 - f * f));
            } else {
                drawHammer(y);
                if (age == FALL) {
                    Fx.sound(world, x, y, z, SoundEvents.BLOCK_ANVIL_LAND, 2f, 0.6f);
                    Fx.sound(world, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE, 1f, 1.2f);
                    for (int i = 0; i < Fx.count(14); i++) {
                        Fx.particle(world, ParticleTypes.EXPLOSION, x + Fx.rnd(1), y + 0.2, z + Fx.rnd(1), 0, 0, 0);
                    }
                    for (int i = 0; i < Fx.count(30); i++) {
                        Fx.particle(world, ParticleTypes.CRIT, x, y + 0.3, z, Fx.rnd(0.8), Math.random() * 0.6, Fx.rnd(0.8));
                    }
                    announce();
                }
                double r = (age - FALL) * 0.8 + 0.5;
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI * 2 / 24;
                    Fx.particle(world, ParticleTypes.CLOUD, x + Math.cos(a) * r, y + 0.1, z + Math.sin(a) * r, 0, 0.02, 0);
                }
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
                boolean flash = (age / 3) % 2 == 0;
                cube(world, dust(flash ? 0xFFFFFF : 0xDD2222, 1.0f), x, y + 0.5, z, 0.5);
                Fx.particle(world, ParticleTypes.SMOKE, x, y + 1.1, z, 0, 0.05, 0);
                Fx.particle(world, ParticleTypes.FLAME, x, y + 1.1, z, 0, 0.02, 0);
            } else if (age == FUSE) {
                Fx.sound(world, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE, 3f, 0.9f);
                Fx.particle(world, ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 0, 0, 0);
                for (int i = 0; i < Fx.count(12); i++) {
                    Fx.particle(world, ParticleTypes.EXPLOSION, x + Fx.rnd(1.5), y + 0.5 + Fx.rnd(1), z + Fx.rnd(1.5), 0, 0, 0);
                }
                for (int i = 0; i < Fx.count(30); i++) {
                    Fx.particle(world, ParticleTypes.LARGE_SMOKE, x, y + 0.5, z, Fx.rnd(0.4), Math.random() * 0.4, Fx.rnd(0.4));
                }
                for (int i = 0; i < Fx.count(30); i++) {
                    Fx.particle(world, ParticleTypes.FLAME, x, y + 0.5, z, Fx.rnd(0.5), Math.random() * 0.5, Fx.rnd(0.5));
                }
            }
            return age >= FUSE + 1;
        }
    }

    // ------------------------------------------------------------------ Fireworks
    static final class Fireworks extends ActiveEffect {
        Fireworks(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        private void burst(double cy, int fireworkCount, int rodCount, double speed) {
            for (int i = 0; i < Fx.count(fireworkCount); i++) {
                double[] d = randomDir();
                Fx.particle(world, ParticleTypes.FIREWORK, x, cy, z, d[0] * speed, d[1] * speed, d[2] * speed);
            }
            for (int i = 0; i < Fx.count(rodCount); i++) {
                double[] d = randomDir();
                Fx.particle(world, ParticleTypes.END_ROD, x, cy, z, d[0] * speed * 0.6, d[1] * speed * 0.6, d[2] * speed * 0.6);
            }
        }

        @Override protected boolean tick() {
            if (age == 0) Fx.sound(world, x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 2f, 1f);
            if (age < 7) {
                Fx.particle(world, ParticleTypes.FIREWORK, x, y + age * 0.9, z, 0, -0.03, 0);
                Fx.particle(world, ParticleTypes.SMOKE, x, y + age * 0.9, z, 0, 0, 0);
            } else if (age == 7) {
                double cy = y + 6.5;
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 3f, 1f);
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 3f, 1f);
                burst(cy, 90, 30, 0.4);
            } else if (age == 9) {
                burst(y + 6.5, 40, 15, 0.2);
            }
            return age >= 10;
        }
    }

    private static double[] randomDir() {
        double u = Math.random() * 2 - 1;
        double a = Math.random() * Math.PI * 2;
        double r = Math.sqrt(1 - u * u);
        return new double[]{r * Math.cos(a), u, r * Math.sin(a)};
    }

    // ------------------------------------------------------------------ Soul release
    static final class SoulRelease extends ActiveEffect {
        static final int DURATION = 50;

        SoulRelease(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            if (age == 0) Fx.sound(world, x, y, z, SoundEvents.PARTICLE_SOUL_ESCAPE, 2f, 1f);
            double ang = age * 0.35;
            double r = 0.7 * (1 - age / 60.0);
            double yy = y + 0.2 + age * 0.07;
            for (int k = 0; k < 2; k++) {
                double a = ang + k * Math.PI;
                double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
                Fx.particle(world, ParticleTypes.SOUL, px, yy, pz, 0, 0.02, 0);
                Fx.particle(world, ParticleTypes.SOUL_FIRE_FLAME, px, yy, pz, 0, 0.01, 0);
            }
            Fx.particle(world, ParticleTypes.SOUL, x, yy, z, 0, 0.03, 0);
            if (age == DURATION - 1) {
                for (int i = 0; i < Fx.count(20); i++) {
                    Fx.particle(world, ParticleTypes.SOUL, x, yy, z, Fx.rnd(0.1), 0.1 + Math.random() * 0.1, Fx.rnd(0.1));
                }
            }
            return age >= DURATION;
        }
    }

    // ------------------------------------------------------------------ Blood burst
    static final class BloodBurst extends ActiveEffect {
        BloodBurst(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            double cy = y + height * 0.6;
            DustParticleEffect blood = dust(0xAA0000, 1.3f);
            if (age == 0) {
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.5f, 0.7f);
                for (int i = 0; i < Fx.count(60); i++) {
                    Fx.particle(world, blood, x, cy, z, Fx.rnd(0.9), Fx.rnd(0.6) + 0.2, Fx.rnd(0.9));
                }
                for (int i = 0; i < Fx.count(8); i++) {
                    Fx.particle(world, ParticleTypes.DAMAGE_INDICATOR, x + Fx.rnd(0.3), cy, z + Fx.rnd(0.3), 0, 0, 0);
                }
            } else if (age < 7) {
                for (int i = 0; i < Fx.count(8); i++) {
                    Fx.particle(world, blood, x + Fx.rnd(0.6), cy + Fx.rnd(0.4), z + Fx.rnd(0.6), 0, -0.3, 0);
                }
            }
            return age >= 8;
        }
    }

    // ------------------------------------------------------------------ Void implosion
    static final class VoidSwirl extends ActiveEffect {
        static final int DURATION = 30;

        VoidSwirl(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            double cy = y + height * 0.5;
            if (age == 0) Fx.sound(world, x, cy, z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
            if (age < DURATION) {
                double r = 3.0 * (1 - age / (double) DURATION) + 0.3;
                for (int k = 0; k < Fx.count(8); k++) {
                    double a = Math.random() * Math.PI * 2 + age * 0.5;
                    double ox = Math.cos(a) * r, oz = Math.sin(a) * r;
                    Fx.particle(world, ParticleTypes.PORTAL, x, cy, z, ox * 0.6, Fx.rnd(0.5), oz * 0.6);
                    Fx.particle(world, ParticleTypes.REVERSE_PORTAL, x + ox, cy + Fx.rnd(0.6), z + oz, 0, 0, 0);
                }
            } else if (age == DURATION) {
                Fx.sound(world, x, cy, z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 2f, 0.6f);
                for (int i = 0; i < Fx.count(40); i++) {
                    double[] d = randomDir();
                    Fx.particle(world, ParticleTypes.END_ROD, x, cy, z, d[0] * 0.5, d[1] * 0.5, d[2] * 0.5);
                }
                for (int i = 0; i < Fx.count(60); i++) {
                    Fx.particle(world, ParticleTypes.PORTAL, x, cy, z, Fx.rnd(1.5), Fx.rnd(1.5), Fx.rnd(1.5));
                }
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
            DustParticleEffect rock = dust(0xFF6600, 3.0f);
            for (int i = 0; i < 4; i++) {
                Fx.particle(world, rock, mx + Fx.rnd(0.4), my + Fx.rnd(0.4), mz + Fx.rnd(0.4), 0, 0, 0);
            }
            for (int i = 0; i < 3; i++) {
                Fx.particle(world, ParticleTypes.FLAME, mx + Fx.rnd(0.5), my + Fx.rnd(0.5), mz + Fx.rnd(0.5), 0.2, 0.3, 0.1);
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
                for (int i = 0; i < Fx.count(60); i++) {
                    Fx.particle(world, ParticleTypes.FLAME, x, y + 0.3, z, Fx.rnd(0.5), Math.random() * 0.7, Fx.rnd(0.5));
                }
                for (int i = 0; i < Fx.count(15); i++) {
                    Fx.particle(world, ParticleTypes.LAVA, x, y + 0.5, z, 0, 0, 0);
                }
                for (int i = 0; i < Fx.count(30); i++) {
                    Fx.particle(world, ParticleTypes.LARGE_SMOKE, x, y + 0.5, z, Fx.rnd(0.3), Math.random() * 0.3, Fx.rnd(0.3));
                }
            }
            return age >= FLIGHT + 1;
        }
    }

    // ------------------------------------------------------------------ Totem pop
    static final class TotemPop extends ActiveEffect {
        TotemPop(ClientWorld w, double x, double y, double z, double h, Text n) { super(w, x, y, z, h, n); }

        @Override protected boolean tick() {
            double cy = y + height * 0.5;
            if (age == 0) {
                Fx.sound(world, x, cy, z, SoundEvents.ITEM_TOTEM_USE, 1.5f, 1f);
                for (int i = 0; i < Fx.count(60); i++) {
                    Fx.particle(world, ParticleTypes.TOTEM_OF_UNDYING, x, cy, z, Fx.rnd(0.6), Fx.rnd(0.5) + 0.3, Fx.rnd(0.6));
                }
            } else if (age == 4) {
                for (int i = 0; i < Fx.count(30); i++) {
                    Fx.particle(world, ParticleTypes.TOTEM_OF_UNDYING, x, cy, z, Fx.rnd(0.4), Fx.rnd(0.4) + 0.4, Fx.rnd(0.4));
                }
            }
            return age >= 5;
        }
    }
}
