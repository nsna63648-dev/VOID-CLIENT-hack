package dev.voidclient.module.combat;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.NumberSetting;
import dev.voidclient.util.Targets;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mace practice: while falling with a mace, attacks the practice mob under your crosshair and shows the
 * estimated smash damage. Aiming and timing the fall stay yours. Singleplayer only.
 */
public final class MaceKillModule extends Module {
    public final NumberSetting minFall = add(new NumberSetting("Min Fall (blocks)", 1.5, 0.5, 30, 0.5));
    public final NumberSetting minCooldown = add(new NumberSetting("Min Cooldown", 0.9, 0.5, 1.0, 0.05));
    public final BooleanSetting requireMace = add(new BooleanSetting("Require Mace", true));
    public final BooleanSetting hostile = add(new BooleanSetting("Hostile Mobs", true));
    public final BooleanSetting passive = add(new BooleanSetting("Passive Mobs", false));

    private int attacks;
    private double lastEstimate = -1;

    public MaceKillModule() {
        super("Mace Kill", "Mace practice: smash attack on the mob you aim at while falling.", Category.COMBAT, true, -1);
    }

    /** Vanilla mace bonus damage curve (per block fallen) plus the 6-damage base. */
    public static double estimateDamage(double fall) {
        double bonus;
        if (fall <= 3) bonus = 4.0 * fall;
        else if (fall <= 8) bonus = 12.0 + 2.0 * (fall - 3);
        else bonus = 22.0 + (fall - 8);
        return 6.0 + bonus;
    }

    @Override
    protected void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (requireMace.isOn() && !p.getMainHandStack().isOf(Items.MACE)) return;
        if (p.isOnGround()) return;
        double fall = p.fallDistance;
        if (fall < minFall.getDouble()) return;
        if (p.getAttackCooldownProgress(0.5f) < minCooldown.getFloat()) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult ehr)) return;
        Entity target = ehr.getEntity();
        if (!Targets.valid(target, hostile.isOn(), passive.isOn())) return;

        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
        attacks++;
        lastEstimate = estimateDamage(fall);
    }

    @Override public String getHudInfo() { return attacks > 0 ? attacks + " smashes" : null; }

    @Override
    public List<String> getPanelLines() {
        List<String> l = new ArrayList<>();
        ClientPlayerEntity p = mc.player;
        double fall = p == null ? 0 : p.fallDistance;
        l.add(String.format(Locale.ROOT, "Fall: %.1f blocks", fall));
        double est = estimateDamage(fall);
        l.add(String.format(Locale.ROOT, "Est. smash: %.1f hp (%.1f hearts)", est, est / 2.0));
        l.add(lastEstimate < 0 ? "Last smash: -" : String.format(Locale.ROOT, "Last smash: %.1f hp", lastEstimate));
        l.add("Smashes: " + attacks);
        return l;
    }
}
