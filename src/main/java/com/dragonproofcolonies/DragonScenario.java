package com.dragonproofcolonies;

import java.util.List;
import java.util.UUID;

import com.dragonproofcolonies.lodge.LodgeContent;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.HomePosition;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.tileentities.AbstractTileEntityColonyBuilding;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Self-test scenario (CI only): founds a colony, builds a level-1 lodge, releases
 * three fire dragons over the colony and checks after a few seconds that:
 *  - a wild dragon is scared (target dropped, flying away from the colony);
 *  - a wild dragon next to its own nest is not scared;
 *  - a tamed dragon is not scared.
 */
final class DragonScenario {
    private static final int CHECK_AFTER_TICKS = 60;

    private static MinecraftServer server;
    private static List<String> failures;
    private static int ticks = -1;
    private static IColony colony;
    private static DragonBaseEntity wild;
    private static DragonBaseEntity nesting;
    private static DragonBaseEntity tamed;
    private static Pig bait;

    private DragonScenario() {
    }

    static void start(MinecraftServer srv, List<String> fails) {
        server = srv;
        failures = fails;
        try {
            setUp(server.overworld());
            ticks = 0;
            NeoForge.EVENT_BUS.addListener(DragonScenario::onTick);
        } catch (Throwable t) {
            DragonProofColonies.LOGGER.error("Self-test: scenario setup failed", t);
            failures.add("scenario setup threw: " + t);
            SelfTest.finish(server, failures);
        }
    }

    private static void setUp(ServerLevel level) {
        BlockPos center = new BlockPos(0, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0), 0);
        level.setChunkForced(0, 0, true);

        FakePlayer founder = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("dpc-founder".getBytes()), "dpc_founder"));
        colony = IColonyManager.getInstance().createColony(level, center, founder, "Selftest", "Dragon Hunters");
        if (colony == null) {
            throw new IllegalStateException("MineColonies refused to create the colony");
        }

        BlockPos lodgePos = center.offset(3, 0, 3);
        level.setBlockAndUpdate(lodgePos, LodgeContent.lodgeBlock.defaultBlockState());
        BlockEntity be = level.getBlockEntity(lodgePos);
        if (!(be instanceof AbstractTileEntityColonyBuilding hutBe)) {
            throw new IllegalStateException("lodge block has no colony building block entity: " + be);
        }
        IBuilding building = colony.getServerBuildingManager().addNewBuilding(hutBe, level);
        if (building == null) {
            throw new IllegalStateException("MineColonies did not accept the lodge as a building");
        }
        building.setBuildingLevel(1);
        DragonProofColonies.LOGGER.info("DPC-SELFTEST: colony {} founded, lodge is a {}", colony.getID(), building.getClass().getSimpleName());

        // Bait inside the colony, so dragons have something to hunt.
        bait = EntityType.PIG.create(level);
        bait.moveTo(center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5);
        bait.setNoAi(true);
        level.addFreshEntity(bait);

        wild = spawnDragon(level, center.offset(6, 12, 0));
        wild.setTarget(bait);

        nesting = spawnDragon(level, center.offset(-6, 12, 0));
        nesting.homePos = new HomePosition(nesting.blockPosition(), level);
        nesting.hasHomePosition = true;

        tamed = spawnDragon(level, center.offset(0, 12, 6));
        tamed.tame(founder);
    }

    private static DragonBaseEntity spawnDragon(ServerLevel level, BlockPos pos) {
        DragonBaseEntity dragon = IafEntities.FIRE_DRAGON.get().create(level);
        if (dragon == null) {
            throw new IllegalStateException("could not create a fire dragon");
        }
        dragon.growDragon(60);
        dragon.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.COMMAND, null);
        dragon.growDragon(60);
        level.addFreshEntity(dragon);
        return dragon;
    }

    private static void onTick(ServerTickEvent.Post event) {
        if (ticks < 0) {
            return;
        }
        if (++ticks < CHECK_AFTER_TICKS) {
            return;
        }
        ticks = -1;
        try {
            check(server.overworld());
        } catch (Throwable t) {
            DragonProofColonies.LOGGER.error("Self-test: scenario check failed", t);
            failures.add("scenario check threw: " + t);
        }
        SelfTest.finish(server, failures);
    }

    private static boolean scared(DragonBaseEntity dragon, long now) {
        return dragon.getPersistentData().getLong("dragonproofcolonies:scaredUntil") > now;
    }

    private static void check(ServerLevel level) {
        long now = level.getGameTime();
        Vec3 center = Vec3.atCenterOf(colony.getCenter());

        if (!wild.isAlive()) {
            failures.add("wild dragon died during the test");
        } else {
            if (!scared(wild, now)) failures.add("wild dragon over the colony was NOT scared");
            if (wild.getTarget() != null) failures.add("scared wild dragon still has a target: " + wild.getTarget());
            Vec3 goal = wild.flightManager.getFlightTarget();
            double goalDist = Math.hypot(goal.x - center.x, goal.z - center.z);
            if (goalDist < 64) failures.add("scared wild dragon is not heading away (flight target " + goal + ")");
            DragonProofColonies.LOGGER.info("DPC-SELFTEST: wild dragon scared={}, flying={}, hovering={}, target={}, flightTarget={}, pos={}",
                    scared(wild, now), wild.isFlying(), wild.isHovering(), wild.getTarget(), goal, wild.position());
        }
        if (nesting.isAlive() && scared(nesting, now)) failures.add("dragon next to its own nest was scared");
        if (tamed.isAlive() && scared(tamed, now)) failures.add("tamed dragon was scared");
        DragonProofColonies.LOGGER.info("DPC-SELFTEST: nesting scared={}, tamed scared={}", scared(nesting, now), scared(tamed, now));

        // The command's lookup must see the lodge.
        DragonRepeller.Guard guard = DragonRepeller.guardOfClosestColony(level, colony.getCenter());
        if (guard == null || guard.lodgeLevel() != 1) failures.add("colony guard lookup did not find the level-1 lodge: " + guard);
    }
}
