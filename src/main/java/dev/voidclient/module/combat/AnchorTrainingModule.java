package dev.voidclient.module.combat;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.NumberSetting;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Respawn-anchor drill. It does not click for you: it watches YOUR anchor charges and detonations and
 * measures charge -> detonate time, best time and run count. Singleplayer only.
 */
public final class AnchorTrainingModule extends Module {
    public final NumberSetting goalMs = add(new NumberSetting("Goal (ms)", 400, 100, 1500, 25));
    public final BooleanSetting showCharge = add(new BooleanSetting("Show Charge", true));
    public final BooleanSetting resetStats = add(new BooleanSetting("Reset Stats", false));

    private boolean armed;
    private long firstChargeNs, lastChargeNs;
    private double lastMs = -1, bestMs = -1, seqMs = -1, totalMs;
    private int runs;

    public AnchorTrainingModule() {
        super("Anchor Training", "Measures your anchor charge -> detonate speed (practice stats).", Category.COMBAT, true, -1);
    }

    /** Registered once at startup; reacts only while the module is active. */
    public static void registerCallbacks(AnchorTrainingModule module) {
        UseBlockCallback.EVENT.register((PlayerEntity player, World world, Hand hand, BlockHitResult hit) -> {
            try {
                if (world.isClient() && player == MinecraftClient.getInstance().player && module.isActive()) {
                    module.onUse(player, world, hand, hit);
                }
            } catch (Throwable ignored) {
                // never let a stats hook break block interaction
            }
            return ActionResult.PASS;
        });
    }

    private void onUse(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        BlockState st = world.getBlockState(hit.getBlockPos());
        if (!st.isOf(Blocks.RESPAWN_ANCHOR)) return;
        int charges = st.get(RespawnAnchorBlock.CHARGES);
        long now = System.nanoTime();
        boolean glowstone = player.getStackInHand(hand).isOf(Items.GLOWSTONE);

        if (glowstone && charges < 4) {
            if (!armed) firstChargeNs = now;
            armed = true;
            lastChargeNs = now;
        } else if (charges > 0 && armed) {
            lastMs = (now - lastChargeNs) / 1_000_000.0;
            seqMs = (now - firstChargeNs) / 1_000_000.0;
            if (bestMs < 0 || lastMs < bestMs) bestMs = lastMs;
            totalMs += lastMs;
            runs++;
            armed = false;
        }
    }

    @Override
    protected void onTick() {
        if (resetStats.isOn()) {
            armed = false;
            lastMs = bestMs = seqMs = -1;
            totalMs = 0;
            runs = 0;
            resetStats.set(false);
        }
    }

    @Override
    public String getHudInfo() { return runs > 0 ? runs + " runs" : null; }

    @Override
    public List<String> getPanelLines() {
        List<String> l = new ArrayList<>();
        l.add(lastMs < 0 ? "Last: -" : String.format(Locale.ROOT, "Last: %.0f ms %s", lastMs, lastMs <= goalMs.getDouble() ? "[OK]" : "[SLOW]"));
        l.add(bestMs < 0 ? "Best: -" : String.format(Locale.ROOT, "Best: %.0f ms", bestMs));
        l.add(runs == 0 ? "Runs: 0" : String.format(Locale.ROOT, "Runs: %d  Avg: %.0f ms", runs, totalMs / runs));
        if (seqMs >= 0) l.add(String.format(Locale.ROOT, "Sequence: %.0f ms", seqMs));
        l.add(String.format(Locale.ROOT, "Goal: %.0f ms", goalMs.getDouble()));
        if (showCharge.isOn() && mc.world != null && mc.crosshairTarget instanceof BlockHitResult bhr
                && bhr.getType() == HitResult.Type.BLOCK) {
            BlockState st = mc.world.getBlockState(bhr.getBlockPos());
            if (st.isOf(Blocks.RESPAWN_ANCHOR)) l.add("Anchor charge: " + st.get(RespawnAnchorBlock.CHARGES) + "/4");
        }
        return l;
    }
}
