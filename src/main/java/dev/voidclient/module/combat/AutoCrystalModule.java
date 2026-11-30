package dev.voidclient.module.combat;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.ModeSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Crystal practice dummy: places an end crystal on the obsidian/bedrock top face you aim at and breaks
 * the crystal you aim at. Aiming stays 100% yours. Singleplayer only.
 */
public final class AutoCrystalModule extends Module {
    public final ModeSetting mode = add(new ModeSetting("Mode", "Both", "Both", "Place", "Break"));
    public final NumberSetting placeDelay = add(new NumberSetting("Place Delay (ticks)", 2, 0, 10, 1));
    public final NumberSetting breakDelay = add(new NumberSetting("Break Delay (ticks)", 1, 0, 10, 1));

    private int placeCd, breakCd;
    private int placed, broken;
    private long lastPlaceNs;
    private double lastCycleMs = -1;

    public AutoCrystalModule() {
        super("Auto Crystal", "Training mode: places/breaks crystals at the block/crystal you aim at.", Category.COMBAT, true, -1);
    }

    @Override protected void onEnable() { placeCd = 0; breakCd = 0; }

    @Override
    protected void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) return;
        if (placeCd > 0) placeCd--;
        if (breakCd > 0) breakCd--;
        if (mc.currentScreen != null) return;

        HitResult hr = mc.crosshairTarget;
        if (hr == null) return;

        if (!mode.is("Place") && hr instanceof EntityHitResult ehr
                && ehr.getEntity() instanceof EndCrystalEntity crystal && breakCd == 0) {
            mc.interactionManager.attackEntity(p, crystal);
            p.swingHand(Hand.MAIN_HAND);
            breakCd = breakDelay.getInt();
            broken++;
            if (lastPlaceNs != 0) lastCycleMs = (System.nanoTime() - lastPlaceNs) / 1_000_000.0;
            return;
        }

        if (!mode.is("Break") && hr instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK && placeCd == 0) {
            Hand hand = p.getMainHandStack().isOf(Items.END_CRYSTAL) ? Hand.MAIN_HAND
                    : p.getOffHandStack().isOf(Items.END_CRYSTAL) ? Hand.OFF_HAND : null;
            if (hand == null || bhr.getSide() != Direction.UP) return;
            BlockPos pos = bhr.getBlockPos();
            BlockState st = mc.world.getBlockState(pos);
            if (!st.isOf(Blocks.OBSIDIAN) && !st.isOf(Blocks.BEDROCK)) return;
            BlockPos up = pos.up();
            if (!mc.world.getBlockState(up).isAir()) return;
            Box space = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
            if (!mc.world.getOtherEntities(null, space).isEmpty()) return;

            mc.interactionManager.interactBlock(p, hand, bhr);
            p.swingHand(hand);
            placeCd = placeDelay.getInt();
            placed++;
            lastPlaceNs = System.nanoTime();
        }
    }

    @Override public String getHudInfo() { return mode.get(); }

    @Override
    public List<String> getPanelLines() {
        List<String> l = new ArrayList<>();
        l.add("Placed: " + placed + "  Broken: " + broken);
        l.add(lastCycleMs < 0 ? "Place -> Break: -" : String.format(Locale.ROOT, "Place -> Break: %.0f ms", lastCycleMs));
        l.add("Mode: " + mode.get());
        return l;
    }
}
