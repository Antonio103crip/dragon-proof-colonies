package com.dragonproofcolonies;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/**
 * Answers one question: is this block inside a MineColonies colony?
 *
 * MineColonies is reached through its public API by reflection, so this mod has
 * no compile-time dependency on it.
 */
public final class ColonyGuard {
    private static final String COLONY_MANAGER = "com.minecolonies.api.colony.IColonyManager";

    private static volatile boolean initialised;
    private static MethodHandle getInstance;
    private static MethodHandle isCoordinateInAnyColony;
    private static boolean warnedAboutFailure;

    private ColonyGuard() {
    }

    /**
     * @return true if dragons must leave the block at {@code pos} alone.
     */
    public static boolean isProtected(Level level, BlockPos pos) {
        if (level == null || pos == null || level.isClientSide() || !Config.LEGACY_BLOCK_PROTECTION.get()) {
            return false;
        }
        if (!init()) {
            return false;
        }
        // MineColonies' check loads the chunk. Dragons only act in loaded chunks,
        // so an unloaded position is simply left untouched.
        if (!level.hasChunkAt(pos)) {
            return true;
        }
        try {
            Object manager = getInstance.invoke();
            return manager != null && (boolean) isCoordinateInAnyColony.invoke(manager, level, pos);
        } catch (Throwable t) {
            if (!warnedAboutFailure) {
                warnedAboutFailure = true;
                DragonProofColonies.LOGGER.error("Could not ask MineColonies about colony borders; dragons are not being restricted", t);
            }
            return false;
        }
    }

    static boolean isHooked() {
        return init();
    }

    private static boolean init() {
        if (initialised) {
            return getInstance != null;
        }
        synchronized (ColonyGuard.class) {
            if (initialised) {
                return getInstance != null;
            }
            try {
                if (ModList.get().isLoaded("minecolonies")) {
                    Class<?> manager = Class.forName(COLONY_MANAGER);
                    MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                    getInstance = lookup.findStatic(manager, "getInstance", MethodType.methodType(manager));
                    isCoordinateInAnyColony = lookup.findVirtual(manager, "isCoordinateInAnyColony",
                            MethodType.methodType(boolean.class, Level.class, BlockPos.class));
                    DragonProofColonies.LOGGER.info("Hooked into MineColonies; dragons will spare colonies");
                } else {
                    DragonProofColonies.LOGGER.warn("MineColonies is not loaded; nothing to protect");
                }
            } catch (ReflectiveOperationException e) {
                getInstance = null;
                isCoordinateInAnyColony = null;
                DragonProofColonies.LOGGER.error("MineColonies API not found where expected; colony protection is off", e);
            }
            initialised = true;
            return getInstance != null;
        }
    }
}
