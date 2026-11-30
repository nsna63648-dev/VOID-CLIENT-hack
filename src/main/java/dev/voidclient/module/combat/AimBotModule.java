package dev.voidclient.module.combat;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.ModeSetting;
import dev.voidclient.setting.NumberSetting;
import dev.voidclient.util.Targets;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Aim trainer: smoothly turns the camera toward the closest practice mob inside your FOV while you hold
 * attack, and shows your angular error. Singleplayer only; players are never targeted.
 */
public final class AimBotModule extends Module {
    public final NumberSetting range = add(new NumberSetting("Range", 5.0, 2.0, 8.0, 0.5));
    public final NumberSetting fov = add(new NumberSetting("FOV", 90, 10, 360, 5));
    public final NumberSetting smoothing = add(new NumberSetting("Smoothing", 8, 1, 30, 1));
    public final ModeSetting aimPoint = add(new ModeSetting("Aim Point", "Body", "Body", "Eyes"));
    public final BooleanSetting hostile = add(new BooleanSetting("Hostile Mobs", true));
    public final BooleanSetting passive = add(new BooleanSetting("Passive Mobs", false));
    public final BooleanSetting visibleOnly = add(new BooleanSetting("Visible Only", true));
    public final BooleanSetting onlyOnAttack = add(new BooleanSetting("Only While Attacking", true));

    private long lastNs;
    private String targetName;
    private double error = -1;
    private long framesTracked, framesOnTarget;

    public AimBotModule() {
        super("Aim Bot", "Aim trainer: smooth camera assist toward practice mobs (singleplayer).", Category.COMBAT, true, -1);
    }

    @Override
    protected void onEnable() {
        lastNs = 0;
        framesTracked = framesOnTarget = 0;
        error = -1;
        targetName = null;
    }

    @Override
    protected void onFrame() {
        ClientPlayerEntity p = mc.player;
        long now = System.nanoTime();
        double dt = lastNs == 0 ? 0 : Math.min(0.1, (now - lastNs) / 1e9);
        lastNs = now;
        if (p == null || mc.world == null) return;

        if (onlyOnAttack.isOn() && !mc.options.attackKey.isPressed()) {
            error = -1;
            targetName = null;
            return;
        }

        Entity target = null;
        float bestYaw = 0, bestPitch = 0;
        double best = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!Targets.valid(e, hostile.isOn(), passive.isOn())) continue;
            if (p.distanceTo(e) > range.getDouble()) continue;
            if (visibleOnly.isOn() && !p.canSee(e)) continue;
            float[] angles = anglesTo(p, point(e));
            double dy = MathHelper.wrapDegrees(angles[0] - p.getYaw());
            double dp = angles[1] - p.getPitch();
            double err = Math.hypot(dy, dp);
            if (err > fov.getDouble() / 2.0) continue;
            if (err < best) { best = err; target = e; bestYaw = angles[0]; bestPitch = angles[1]; }
        }

        if (target == null) {
            error = -1;
            targetName = null;
            return;
        }

        targetName = target.getName().getString();
        float dyaw = MathHelper.wrapDegrees(bestYaw - p.getYaw());
        float dpitch = bestPitch - p.getPitch();
        error = Math.hypot(dyaw, dpitch);
        framesTracked++;
        if (error < 2.0) framesOnTarget++;

        double f = 1.0 - Math.exp(-smoothing.getDouble() * dt);
        p.setYaw(p.getYaw() + (float) (dyaw * f));
        p.setPitch(MathHelper.clamp(p.getPitch() + (float) (dpitch * f), -90f, 90f));
    }

    private Vec3d point(Entity e) {
        return aimPoint.is("Eyes") ? e.getEyePos() : e.getBoundingBox().getCenter();
    }

    private static float[] anglesTo(ClientPlayerEntity p, Vec3d to) {
        Vec3d d = to.subtract(p.getEyePos());
        float yaw = MathHelper.wrapDegrees((float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new float[]{yaw, pitch};
    }

    @Override public String getHudInfo() { return targetName; }

    @Override
    public List<String> getPanelLines() {
        List<String> l = new ArrayList<>();
        l.add("Target: " + (targetName == null ? "-" : targetName));
        l.add(error < 0 ? "Error: -" : String.format(Locale.ROOT, "Error: %.1f deg", error));
        double pct = framesTracked == 0 ? 0 : 100.0 * framesOnTarget / framesTracked;
        l.add(String.format(Locale.ROOT, "On target: %.0f%%", pct));
        return l;
    }
}
