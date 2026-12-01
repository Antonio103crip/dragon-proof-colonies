package com.dragonproofcolonies.trophy;

import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.entity.DragonSkullEntity;
import com.iafenvoy.iceandfire.item.DragonEggItem;
import com.iafenvoy.iceandfire.item.DragonSkullItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Rules for trophies: what goes where, and how a displayed skull or egg is protected.
 * A displayed trophy is a real Ice and Fire entity tagged with the position of its
 * trophy block. It cannot be broken or picked up (the item lives in the block), and a
 * displayed egg is frozen in time, so it never hatches.
 */
public final class Trophies {
    static final String TAG = "dragonproofcolonies:trophyBlock";

    private Trophies() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Trophies::onEntityTick);
        NeoForge.EVENT_BUS.addListener(Trophies::onAttack);
    }

    static boolean accepts(TrophyBlock.Kind kind, ItemStack stack) {
        return kind == TrophyBlock.Kind.MOUNT ? stack.getItem() instanceof DragonSkullItem : stack.getItem() instanceof DragonEggItem;
    }

    static Component wrongItemMessage(TrophyBlock.Kind kind) {
        return Component.translatable(kind == TrophyBlock.Kind.MOUNT
                ? "message.dragonproofcolonies.mount_needs_skull" : "message.dragonproofcolonies.pedestal_needs_egg");
    }

    static boolean isDisplayType(Entity e) {
        return e instanceof DragonSkullEntity || e instanceof DragonEggEntity;
    }

    static void markAsDisplay(Entity e, BlockPos trophyBlock) {
        e.getPersistentData().putLong(TAG, trophyBlock.asLong());
        e.setInvulnerable(true);
    }

    public static boolean isDisplay(Entity e) {
        return e != null && e.getPersistentData().contains(TAG);
    }

    /** A displayed egg does not age (so it never hatches) and is not moved around. */
    private static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof DragonEggEntity egg && isDisplay(egg)) {
            event.setCanceled(true);
        }
    }

    /** Punching a displayed trophy does nothing; take it down at its block instead. */
    private static void onAttack(AttackEntityEvent event) {
        if (isDisplay(event.getTarget())) {
            event.setCanceled(true);
        }
    }
}
