package com.killeffectsx.fx;

import com.killeffectsx.KillConfig;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Small helpers shared by every effect plus the list of currently running effects. */
public final class Fx {
    private Fx() {}

    private static final List<ActiveEffect> ACTIVE = new ArrayList<>();

    public static void start(ActiveEffect e) {
        ACTIVE.add(e);
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static void tickAll(ClientWorld current) {
        Iterator<ActiveEffect> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveEffect e = it.next();
            if (e.world != current || e.run()) it.remove();
        }
    }

    public static void particle(ClientWorld w, ParticleEffect p, double x, double y, double z,
                                double vx, double vy, double vz) {
        w.addParticleClient(p, x, y, z, vx, vy, vz);
    }

    public static void sound(ClientWorld w, double x, double y, double z, SoundEvent s, float vol, float pitch) {
        w.playSoundClient(x, y, z, s, SoundCategory.PLAYERS, vol * KillConfig.get().volume, pitch, false);
    }

    /** Some vanilla sounds are exposed as registry entries; this overload accepts both kinds. */
    public static void sound(ClientWorld w, double x, double y, double z, RegistryEntry<SoundEvent> s, float vol, float pitch) {
        sound(w, x, y, z, s.value(), vol, pitch);
    }

    /** Scales a base particle count by the user's intensity setting. */
    public static int count(int base) {
        return Math.max(1, Math.round(base * KillConfig.get().intensity));
    }

    public static double rnd(double range) {
        return (Math.random() * 2 - 1) * range;
    }
}
