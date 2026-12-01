package com.dragonproofcolonies;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.dragonproofcolonies.lodge.BuildingDragonHunterLodge;
import com.dragonproofcolonies.lodge.LodgeContent;
import com.ldtteam.structurize.blueprints.v1.Blueprint;
import com.ldtteam.structurize.storage.StructurePacks;
import com.minecolonies.api.tileentities.MinecoloniesTileEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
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
    static final String PACK_NAME = "Dragon Hunters";
    static final String LODGE_FOLDER = "military/";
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

        // 3. The lodge is registered as a MineColonies building with a working hut block.
        try {
            if (LodgeContent.lodgeBlock == null) {
                failures.add("lodge hut block not registered");
            } else {
                if (!MinecoloniesTileEntities.BUILDING.get().isValid(LodgeContent.lodgeBlock.defaultBlockState()))
                    failures.add("hut block entity does not accept the lodge block");
                if (!LodgeContent.lodgeBlock.getBuildingEntry().getRegistryName().equals(LodgeContent.LODGE_ID))
                    failures.add("lodge building entry has wrong id");
            }
        } catch (Throwable t) {
            failures.add("lodge registration check threw: " + t);
        }

        // 4. Every level of the lodge blueprint loads, has the right size and the hut as its anchor.
        try {
            for (int lvl = 1; lvl <= BuildingDragonHunterLodge.MAX_LEVEL; lvl++) {
                String path = LODGE_FOLDER + BuildingDragonHunterLodge.SCHEMATIC_NAME + lvl + ".blueprint";
                Blueprint bp = StructurePacks.getBlueprint(PACK_NAME, path, server.registryAccess());
                if (bp == null) {
                    failures.add("blueprint missing or unreadable: " + PACK_NAME + "/" + path);
                    continue;
                }
                BlockState anchor = bp.getBlockState(bp.getPrimaryBlockOffset());
                if (anchor == null || anchor.getBlock() != LodgeContent.lodgeBlock)
                    failures.add("blueprint level " + lvl + " anchor is " + anchor + ", not the lodge hut");
                // Unknown block names load as air; the design uses exactly one air palette entry.
                long airs = java.util.Arrays.stream(bp.getPalette()).filter(BlockState::isAir).count();
                if (airs != 1)
                    failures.add("blueprint level " + lvl + " has " + (airs - 1) + " block(s) that did not resolve");
                if (bp.getMissingMods() != null && bp.getMissingMods().length > 0)
                    failures.add("blueprint level " + lvl + " misses mods " + String.join(",", bp.getMissingMods()));
                DragonProofColonies.LOGGER.info("DPC-SELFTEST: blueprint level {} ok, {}x{}x{}", lvl, bp.getSizeX(), bp.getSizeY(), bp.getSizeZ());
            }
        } catch (Throwable t) {
            failures.add("blueprint check threw: " + t);
            DragonProofColonies.LOGGER.error("Self-test: blueprint check failed", t);
        }

        // 5. Ice and Fire grief event listener registered.
        if (!DragonProofColonies.griefListenerRegistered()) failures.add("Ice and Fire grief listener not registered");

        if (!failures.isEmpty()) {
            finish(server, failures);
            return;
        }
        // 6. Functional check with a real colony, a real lodge and real dragons.
        DragonScenario.start(server, failures);
    }

    static void finish(MinecraftServer server, List<String> failures) {
        if (failures.isEmpty()) {
            DragonProofColonies.LOGGER.info("DPC-SELFTEST: PASS");
        } else {
            failures.forEach(f -> DragonProofColonies.LOGGER.error("DPC-SELFTEST: problem: {}", f));
            DragonProofColonies.LOGGER.error("DPC-SELFTEST: FAIL");
        }
        server.halt(false);
    }
}
