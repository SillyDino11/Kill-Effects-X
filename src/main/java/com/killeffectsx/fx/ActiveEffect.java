package com.killeffectsx.fx;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;

/** A visual effect that lives for several ticks. */
public abstract class ActiveEffect {
    public final ClientWorld world;
    protected final double x, y, z, height;
    protected final Text targetName;
    protected int age = 0;

    protected ActiveEffect(ClientWorld world, double x, double y, double z, double height, Text targetName) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.height = height;
        this.targetName = targetName;
    }

    /** Called once per client tick. Return true when the effect is finished. */
    public final boolean run() {
        boolean done = tick();
        age++;
        return done;
    }

    protected abstract boolean tick();
}
