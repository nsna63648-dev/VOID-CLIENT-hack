package dev.voidclient.module.combat;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Keeps a Totem of Undying in the off-hand (swaps it from the inventory). Singleplayer only. */
public final class AutoTotemModule extends Module {
    public final NumberSetting health = add(new NumberSetting("Health", 20, 1, 20, 1));
    public final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 1, 0, 10, 1));

    private int cooldown;

    public AutoTotemModule() {
        super("Auto Totem", "Moves a totem into the off-hand when it is empty and health <= Health.", Category.COMBAT, true, -1);
    }

    @Override protected void onEnable() { cooldown = 0; }

    @Override
    protected void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) return;
        if (cooldown > 0) { cooldown--; return; }
        if (mc.currentScreen != null) return;
        if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (p.getHealth() + p.getAbsorptionAmount() > health.getFloat()) return;

        int slot = findTotem(p);
        if (slot < 0) return;
        // inventory index -> player screen handler slot id (hotbar 0-8 => 36-44), button 40 = swap with off-hand
        int slotId = slot < 9 ? slot + 36 : slot;
        mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slotId, 40, SlotActionType.SWAP, p);
        cooldown = delay.getInt();
    }

    private int findTotem(ClientPlayerEntity p) {
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }

    @Override
    public String getHudInfo() {
        ClientPlayerEntity p = mc.player;
        if (p == null) return null;
        int count = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) ? p.getOffHandStack().getCount() : 0;
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) count += p.getInventory().getStack(i).getCount();
        }
        return "x" + count;
    }
}
