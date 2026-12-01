package com.dragonproofcolonies;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Runs only when the JVM is started with -Ddragonproofcolonies.selftest=true (the
 * selfTest Gradle run used by CI). Checks that everything hooks up against the real
 * Ice and Fire CE and MineColonies jars, prints a verdict line, and stops the server.
 */
final class SelfTest {
    static final String PROPERTY = "dragonproofcolonies.selftest";
    private static final String TARGET = "com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager";

    private SelfTest() {
    }

    static void registerIfRequested() {
        if (Boolean.getBoolean(PROPERTY)) {
            NeoForge.EVENT_BUS.addListener(SelfTest::onServerStarted);
        }
    }

    private static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        List<String> failures = new ArrayList<>();

        // 1. Loading the target class applies the mixin; a failed injection throws here.
        try {
            Class<?> target = Class.forName(TARGET, true, SelfTest.class.getClassLoader());
            boolean destroyHook = false;
            boolean setHook = false;
            for (Method m : target.getDeclaredMethods()) {
                String name = m.getName();
                destroyHook |= name.contains("guardDestroy");
                setHook |= name.contains("guardSet");
            }
            if (!destroyHook) failures.add("destroyBlock wrapper not merged into " + TARGET);
            if (!setHook) failures.add("setBlockAndUpdate wrapper not merged into " + TARGET);
        } catch (Throwable t) {
            failures.add("loading " + TARGET + " failed: " + t);
            DragonProofColonies.LOGGER.error("Self-test: mixin target failed to load", t);
        }

        // 2. MineColonies API reachable and answering.
        ServerLevel overworld = server.overworld();
        try {
            ColonyGuard.isProtected(overworld, BlockPos.ZERO);
            if (!ColonyGuard.isHooked()) failures.add("MineColonies API not hooked");
        } catch (Throwable t) {
            failures.add("colony check threw: " + t);
        }

        // 3. Ice and Fire grief event listener registered.
        if (!DragonProofColonies.griefListenerRegistered()) failures.add("Ice and Fire grief listener not registered");

        if (failures.isEmpty()) {
            DragonProofColonies.LOGGER.info("DPC-SELFTEST: PASS");
        } else {
            failures.forEach(f -> DragonProofColonies.LOGGER.error("DPC-SELFTEST: problem: {}", f));
            DragonProofColonies.LOGGER.error("DPC-SELFTEST: FAIL");
        }
        server.halt(false);
    }
}
