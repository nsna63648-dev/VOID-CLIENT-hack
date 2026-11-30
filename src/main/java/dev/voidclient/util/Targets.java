package dev.voidclient.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;

/** Which entities the training modules may practise on. Players are never targets. */
public final class Targets {
    private Targets() {}

    public static boolean valid(Entity e, boolean hostile, boolean passive) {
        if (!(e instanceof LivingEntity le)) return false;
        if (e == MinecraftClient.getInstance().player) return false;
        if (e instanceof PlayerEntity || e instanceof ArmorStandEntity) return false;
        if (!le.isAlive() || le.isSpectator()) return false;
        if (e instanceof Monster) return hostile;
        return passive;
    }
}
