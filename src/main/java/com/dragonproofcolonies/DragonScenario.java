package com.dragonproofcolonies;

import java.util.List;
import java.util.UUID;

import com.dragonproofcolonies.lodge.LodgeContent;
import com.dragonproofcolonies.trophy.TrophyBlock;
import com.dragonproofcolonies.trophy.TrophyBlockEntity;
import com.dragonproofcolonies.trophy.TrophyContent;
import com.dragonproofcolonies.trophy.Trophies;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.entity.DragonSkullEntity;
import com.iafenvoy.iceandfire.item.DragonEggItem;
import com.iafenvoy.iceandfire.item.DragonSkullItem;
import com.iafenvoy.iceandfire.item.component.DragonSkullComponent;
import com.iafenvoy.iceandfire.registry.IafDataComponents;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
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
    private static FakePlayer founderPlayer;
    private static BlockPos mountPos;
    private static BlockPos pedestalPos;
    private static int eggAgeAtStart;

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

        FakePlayer founder = founderPlayer = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("dpc-founder".getBytes()), "dpc_founder"));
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

        // Away from the wild test dragon, in loaded spawn chunks. The other two dragons
        // only need to be checked for "not scared", so they stay still.
        nesting.setNoAi(true);
        tamed.setNoAi(true);
        setUpTrophies(level, center.offset(24, 0, 24), founder);
    }

    /** Hang a real skull on a mount and put a real egg on a pedestal, as a player would. */
    private static void setUpTrophies(ServerLevel level, BlockPos base, FakePlayer player) {
        BlockPos wall = base.above(2);
        level.setBlockAndUpdate(wall.south(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        mountPos = wall;
        level.setBlockAndUpdate(mountPos, TrophyContent.TROPHY_MOUNT.get().defaultBlockState()
                .setValue(TrophyBlock.FACING, net.minecraft.core.Direction.NORTH));
        pedestalPos = base.east(4);
        level.setBlockAndUpdate(pedestalPos, TrophyContent.TROPHY_PEDESTAL.get().defaultBlockState());

        ItemStack skull = new ItemStack(IafItems.DRAGON_SKULL_ICE.get());
        skull.set(IafDataComponents.DRAGON_SKULL.get(), new DragonSkullComponent(3, 60));
        player.setItemInHand(InteractionHand.MAIN_HAND, skull);
        ((TrophyBlockEntity) level.getBlockEntity(mountPos)).putUp(player, InteractionHand.MAIN_HAND);
        if (!player.getMainHandItem().isEmpty()) failures.add("putting up the skull did not take it from the player");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DragonEggItem.EGGS.values().iterator().next()));
        ((TrophyBlockEntity) level.getBlockEntity(pedestalPos)).putUp(player, InteractionHand.MAIN_HAND);
        if (!player.getMainHandItem().isEmpty()) failures.add("putting up the egg did not take it from the player");

        DragonEggEntity egg = displayed(level, pedestalPos, DragonEggEntity.class);
        if (egg == null) {
            failures.add("no egg on display after putting it up");
        } else {
            eggAgeAtStart = egg.getDragonAge();
            egg.hurt(level.damageSources().generic(), 5);
        }
        DragonSkullEntity shown = displayed(level, mountPos, DragonSkullEntity.class);
        if (shown == null) {
            failures.add("no skull on display after hanging it");
        } else {
            shown.hurt(level.damageSources().playerAttack(player), 5);
        }
    }

    private static <T extends net.minecraft.world.entity.Entity> T displayed(ServerLevel level, BlockPos block, Class<T> type) {
        return level.getEntitiesOfClass(type, new net.minecraft.world.phys.AABB(block).inflate(2), Trophies::isDisplay)
                .stream().findFirst().orElse(null);
    }

    private static void checkTrophies(ServerLevel level) {
        DragonEggEntity egg = displayed(level, pedestalPos, DragonEggEntity.class);
        DragonSkullEntity skull = displayed(level, mountPos, DragonSkullEntity.class);
        if (egg == null || !egg.isAlive()) failures.add("displayed egg did not survive a hit");
        else if (egg.getDragonAge() != eggAgeAtStart) failures.add("displayed egg kept ageing (could hatch)");
        if (skull == null || !skull.isAlive()) failures.add("displayed skull did not survive a hit");
        long loose = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(mountPos).inflate(8)).size();
        if (loose > 0) failures.add("hitting a trophy dropped " + loose + " item(s): a copy was made");

        ((TrophyBlockEntity) level.getBlockEntity(mountPos)).takeDown(founderPlayer);
        ((TrophyBlockEntity) level.getBlockEntity(pedestalPos)).takeDown(founderPlayer);
        int skulls = 0, eggs = 0;
        for (ItemStack st : founderPlayer.getInventory().items) {
            if (st.getItem() instanceof DragonSkullItem) skulls += st.getCount();
            if (st.getItem() instanceof DragonEggItem) eggs += st.getCount();
        }
        if (skulls != 1 || eggs != 1) failures.add("taking trophies down returned " + skulls + " skull(s), " + eggs + " egg(s), expected 1 and 1");
        if (displayed(level, mountPos, DragonSkullEntity.class) != null || displayed(level, pedestalPos, DragonEggEntity.class) != null)
            failures.add("display entities stayed after taking trophies down");
        DragonProofColonies.LOGGER.info("DPC-SELFTEST: trophies: egg age {} -> {}, returned {} skull(s) and {} egg(s)",
                eggAgeAtStart, egg == null ? -1 : egg.getDragonAge(), skulls, eggs);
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

        checkTrophies(level);

        // The command's lookup must see the lodge.
        DragonRepeller.Guard guard = DragonRepeller.guardOfClosestColony(level, colony.getCenter());
        if (guard == null || guard.lodgeLevel() != 1) failures.add("colony guard lookup did not find the level-1 lodge: " + guard);
    }
}
