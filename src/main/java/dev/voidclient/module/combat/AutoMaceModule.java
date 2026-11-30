package dev.voidclient.module.combat;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.NumberSetting;
import dev.voidclient.util.Targets;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Mace practice helper: while you fall onto a practice mob, selects the mace from your hotbar and (optionally)
 * switches back after landing. Pair it with Mace Kill for the attack. Singleplayer only.
 */
public final class AutoMaceModule extends Module {
    public final NumberSetting minFall = add(new NumberSetting("Min Fall (blocks)", 1.5, 0.5, 30, 0.5));
    public final NumberSetting radius = add(new NumberSetting("Search Radius", 4.0, 1.0, 8.0, 0.5));
    public final BooleanSetting swapBack = add(new BooleanSetting("Swap Back", true));
    public final BooleanSetting hostile = add(new BooleanSetting("Hostile Mobs", true));
    public final BooleanSetting passive = add(new BooleanSetting("Passive Mobs", false));

    private int previousSlot = -1;
    private boolean falling;
    private String targetName;

    public AutoMaceModule() {
        super("Auto Mace", "Mace practice: equips the hotbar mace when you fall onto a mob.", Category.COMBAT, true, -1);
    }

    @Override protected void onEnable() { previousSlot = -1; }

    @Override
    protected void onDisable() {
        restore();
    }

    private void restore() {
        ClientPlayerEntity p = mc.player;
        if (p != null && previousSlot >= 0 && swapBack.isOn()) p.getInventory().setSelectedSlot(previousSlot);
        previousSlot = -1;
    }

    @Override
    protected void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.currentScreen != null) return;

        falling = !p.isOnGround() && p.fallDistance >= minFall.getDouble();
        Entity target = falling ? findTarget(p) : null;
        targetName = target == null ? null : target.getName().getString();

        if (target != null && !p.getMainHandStack().isOf(Items.MACE)) {
            int slot = findMaceInHotbar(p);
            if (slot >= 0) {
                if (previousSlot < 0) previousSlot = p.getInventory().getSelectedSlot();
                p.getInventory().setSelectedSlot(slot);
            }
        } else if (previousSlot >= 0 && p.isOnGround()) {
            restore();
        }
    }

    private Entity findTarget(ClientPlayerEntity p) {
        double r = radius.getDouble();
        Box box = p.getBoundingBox().expand(r, 0, r).stretch(0, -6.0, 0);
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : mc.world.getOtherEntities(p, box, en -> Targets.valid(en, hostile.isOn(), passive.isOn()))) {
            double d = p.distanceTo(e);
            if (d < bestDist) { bestDist = d; best = e; }
        }
        return best;
    }

    private int findMaceInHotbar(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) if (p.getInventory().getStack(i).isOf(Items.MACE)) return i;
        return -1;
    }

    @Override public String getHudInfo() { return targetName; }

    @Override
    public List<String> getPanelLines() {
        ClientPlayerEntity p = mc.player;
        List<String> l = new ArrayList<>();
        l.add("Falling: " + (falling ? "yes" : "no"));
        l.add("Target below: " + (targetName == null ? "-" : targetName));
        l.add("Mace in hotbar: " + (p != null && findMaceInHotbar(p) >= 0 ? "yes" : "NO"));
        return l;
    }
}
