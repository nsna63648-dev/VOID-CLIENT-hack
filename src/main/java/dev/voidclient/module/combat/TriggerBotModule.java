package dev.voidclient.module.combat;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.NumberSetting;
import dev.voidclient.util.Targets;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Target training: attacks the practice mob under your crosshair once the weapon cooldown is ready and
 * reports your crosshair-to-hit reaction time. You still do all the aiming. Singleplayer only.
 */
public final class TriggerBotModule extends Module {
    public final NumberSetting minCooldown = add(new NumberSetting("Min Cooldown", 0.9, 0.5, 1.0, 0.05));
    public final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 0, 0, 10, 1));
    public final BooleanSetting hostile = add(new BooleanSetting("Hostile Mobs", true));
    public final BooleanSetting passive = add(new BooleanSetting("Passive Mobs", false));

    private Entity current;
    private int onTargetTicks;
    private long enteredNs;
    private boolean reactionRecorded;
    private int hits;
    private double lastReactionMs = -1, totalReactionMs;
    private int reactionCount;

    public TriggerBotModule() {
        super("Trigger Bot", "Target training: auto-attacks the mob under your crosshair, tracks reaction time.", Category.COMBAT, true, -1);
    }

    @Override protected void onEnable() { current = null; onTargetTicks = 0; }

    @Override
    protected void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || mc.currentScreen != null) return;

        Entity target = null;
        if (mc.crosshairTarget instanceof EntityHitResult ehr
                && Targets.valid(ehr.getEntity(), hostile.isOn(), passive.isOn())) {
            target = ehr.getEntity();
        }
        if (target == null) { current = null; return; }

        if (target != current) {
            current = target;
            onTargetTicks = 0;
            enteredNs = System.nanoTime();
            reactionRecorded = false;
        }
        onTargetTicks++;
        if (onTargetTicks <= delay.getInt()) return;
        if (p.isUsingItem()) return;
        if (p.getAttackCooldownProgress(0.5f) < minCooldown.getFloat()) return;

        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
        hits++;
        if (!reactionRecorded) {
            reactionRecorded = true;
            lastReactionMs = (System.nanoTime() - enteredNs) / 1_000_000.0;
            totalReactionMs += lastReactionMs;
            reactionCount++;
        }
    }

    @Override public String getHudInfo() { return hits > 0 ? hits + " hits" : null; }

    @Override
    public List<String> getPanelLines() {
        List<String> l = new ArrayList<>();
        l.add("Hits: " + hits);
        l.add(lastReactionMs < 0 ? "Reaction: -" : String.format(Locale.ROOT, "Reaction: %.0f ms", lastReactionMs));
        l.add(reactionCount == 0 ? "Avg: -" : String.format(Locale.ROOT, "Avg: %.0f ms", totalReactionMs / reactionCount));
        l.add("Target: " + (current == null ? "-" : current.getName().getString()));
        return l;
    }
}
