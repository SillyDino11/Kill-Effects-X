package com.killeffectsx;

import com.killeffectsx.fx.Effects;
import com.killeffectsx.fx.Fx;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Works out when YOU killed something and with which weapon, entirely on the client:
 *  - melee hits are remembered when you swing at an entity,
 *  - arrows / crossbow bolts / tridents you own are sampled every tick, so a death next to
 *    one of them is credited to that weapon,
 *  - every tick we look for newly-dead living entities and fire the configured effect.
 */
public final class KillTracker {
    private KillTracker() {}

    private static long tick;
    private static long lastSpearUse = -1000;
    private static final Map<Integer, Attack> MELEE = new HashMap<>();
    private static final Map<Integer, Proj> PROJS = new HashMap<>();
    private static final Set<Integer> HANDLED = new HashSet<>();

    private record Attack(WeaponType weapon, long tick) {}

    private static final class Proj {
        WeaponType weapon;
        double x, y, z, nx, ny, nz;
        long last;
    }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (world.isClient() && player == mc.player && entity instanceof LivingEntity) {
                MELEE.put(entity.getId(), new Attack(WeaponType.fromStack(player.getMainHandStack()), tick));
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(KillTracker::onTick);
    }

    private static void onTick(MinecraftClient mc) {
        tick++;
        ClientWorld w = mc.world;
        ClientPlayerEntity p = mc.player;
        if (w == null || p == null) {
            MELEE.clear();
            PROJS.clear();
            HANDLED.clear();
            Fx.clear();
            return;
        }

        Fx.tickAll(w);
        if (WeaponType.isSpear(p.getMainHandStack()) && p.isUsingItem()) lastSpearUse = tick;

        List<LivingEntity> dead = new ArrayList<>();
        for (Entity e : w.getEntities()) {
            if (e instanceof PersistentProjectileEntity proj) {
                if (proj.getOwner() == p) {
                    Proj pr = PROJS.computeIfAbsent(proj.getId(), id -> {
                        Proj n = new Proj();
                        n.weapon = guessWeapon(proj, p);
                        return n;
                    });
                    Vec3d v = proj.getVelocity();
                    pr.x = proj.getX();
                    pr.y = proj.getY();
                    pr.z = proj.getZ();
                    pr.nx = pr.x + v.x;
                    pr.ny = pr.y + v.y;
                    pr.nz = pr.z + v.z;
                    pr.last = tick;
                }
            } else if (e instanceof LivingEntity le && le != p && le.isDead() && !HANDLED.contains(le.getId())) {
                dead.add(le);
            }
        }

        KillConfig cfg = KillConfig.get();
        for (LivingEntity le : dead) {
            HANDLED.add(le.getId());
            if (!cfg.enabled || le instanceof ArmorStandEntity) continue;
            boolean targetOk = switch (cfg.targets) {
                case ALL -> true;
                case HOSTILE -> le instanceof Monster;
                case PLAYERS -> le instanceof PlayerEntity;
            };
            if (!targetOk) continue;
            WeaponType weapon = resolveWeapon(le, p);
            if (weapon == null) continue;
            EffectType type = cfg.effectFor(weapon);
            if (type == EffectType.NONE) continue;
            Effects.spawn(type, w, le.getX(), le.getY(), le.getZ(), le.getHeight(), le.getName());
        }

        if (tick % 200 == 0) {
            HANDLED.removeIf(id -> w.getEntityById(id) == null);
            MELEE.entrySet().removeIf(en -> tick - en.getValue().tick() > 200);
            PROJS.values().removeIf(pr -> tick - pr.last > 100);
        }
    }

    private static WeaponType resolveWeapon(LivingEntity le, ClientPlayerEntity p) {
        Box box = le.getBoundingBox().expand(1.2);
        WeaponType best = null;
        long bestTick = -1;
        for (Proj pr : PROJS.values()) {
            if (tick - pr.last <= 3
                    && (box.contains(pr.x, pr.y, pr.z) || box.contains(pr.nx, pr.ny, pr.nz))
                    && pr.last > bestTick) {
                best = pr.weapon;
                bestTick = pr.last;
            }
        }
        if (best != null) return best;
        Attack a = MELEE.get(le.getId());
        if (a != null && tick - a.tick() <= 60) return a.weapon();
        // Spear charge/lunge attacks are not regular attack clicks, so credit them by proximity.
        if (tick - lastSpearUse <= 20 && WeaponType.isSpear(p.getMainHandStack()) && le.distanceTo(p) <= 8) {
            return WeaponType.SPEAR;
        }
        return null;
    }

    private static WeaponType guessWeapon(PersistentProjectileEntity proj, ClientPlayerEntity p) {
        if (proj instanceof TridentEntity) return WeaponType.TRIDENT;
        ItemStack main = p.getMainHandStack();
        ItemStack off = p.getOffHandStack();
        if (main.isOf(Items.CROSSBOW) || (!main.isOf(Items.BOW) && off.isOf(Items.CROSSBOW))) {
            return WeaponType.CROSSBOW;
        }
        return WeaponType.BOW;
    }

    /** Plays an effect a few blocks in front of the player (used by the "Test" buttons). */
    public static void preview(EffectType type) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || type == EffectType.NONE) return;
        double yaw = Math.toRadians(mc.player.getYaw());
        double x = mc.player.getX() - Math.sin(yaw) * 5;
        double z = mc.player.getZ() + Math.cos(yaw) * 5;
        Effects.spawn(type, mc.world, x, mc.player.getY(), z, 1.8, Text.literal("Test Dummy"));
    }
}
