package com.dragonproofcolonies;

import com.dragonproofcolonies.lodge.BuildingDragonHunterLodge;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Scares wild Ice and Fire dragons away from colonies that have a dragon hunter's lodge.
 *
 * Every half second each wild dragon checks whether it is inside, or within the
 * lodge's scare zone around, a colony with a built lodge. If so (and it is not
 * guarding its own nest), it gets scared: for a while it drops its target, stops
 * breathing fire and flies off directly away from the colony.
 */
public final class DragonRepeller {
    private static final String SCARED_UNTIL = "dragonproofcolonies:scaredUntil";
    private static final String FLEE_X = "dragonproofcolonies:fleeX";
    private static final String FLEE_Y = "dragonproofcolonies:fleeY";
    private static final String FLEE_Z = "dragonproofcolonies:fleeZ";
    private static final int CHECK_INTERVAL = 10;
    private static final int PROBE_DIRECTIONS = 8;

    private DragonRepeller() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DragonRepeller::onEntityTick);
    }

    /** A colony that has a built lodge, and how far its scare zone reaches past the border. */
    public record Guard(IColony colony, int lodgeLevel, int buffer) {
    }

    private static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof DragonBaseEntity dragon) || !(dragon.level() instanceof ServerLevel level)) {
            return;
        }
        if (!Config.REPEL_DRAGONS.get() || dragon.isTame() || dragon.isVehicle() || !dragon.isAlive() || dragon.isModelDead()) {
            return;
        }

        CompoundTag data = dragon.getPersistentData();
        long now = level.getGameTime();
        if (data.getLong(SCARED_UNTIL) > now) {
            keepFleeing(dragon, data);
            return;
        }
        if (dragon.tickCount % CHECK_INTERVAL != 0 || dragon.isSleeping() || isGuardingNest(dragon)) {
            return;
        }

        Guard guard = findGuardNear(level, dragon);
        if (guard != null) {
            scare(level, dragon, guard, data, now);
        }
    }

    private static boolean isGuardingNest(DragonBaseEntity dragon) {
        if (dragon.homePos == null) {
            return false;
        }
        int r = Config.NEST_RADIUS.get();
        return dragon.homePos.getPosition().distSqr(dragon.blockPosition()) <= (double) r * r;
    }

    /**
     * @return the guarded colony the dragon is in or approaching, or null.
     */
    @Nullable
    static Guard findGuardNear(ServerLevel level, DragonBaseEntity dragon) {
        Guard guard = guardOfClosestColony(level, dragon.blockPosition());
        if (guard == null) {
            return null;
        }
        IColony colony = guard.colony();
        BlockPos pos = dragon.blockPosition();
        if (inColony(level, colony, pos)) {
            return guard;
        }
        // Is something it is hunting inside the colony?
        LivingEntity target = dragon.getTarget();
        if (target != null && inColony(level, colony, target.blockPosition())) {
            return guard;
        }
        // Is the colony border within the scare zone around the dragon?
        int buffer = guard.buffer();
        if (buffer > 0) {
            for (int i = 0; i < PROBE_DIRECTIONS; i++) {
                double angle = Math.PI * 2 * i / PROBE_DIRECTIONS;
                for (int step = 1; step <= 2; step++) {
                    double d = buffer * step / 2.0;
                    BlockPos probe = BlockPos.containing(pos.getX() + Math.cos(angle) * d, pos.getY(), pos.getZ() + Math.sin(angle) * d);
                    if (inColony(level, colony, probe)) {
                        return guard;
                    }
                }
            }
        }
        return null;
    }

    /** Lodge info for the colony closest to {@code pos}, if that colony has a built lodge. */
    @Nullable
    public static Guard guardOfClosestColony(ServerLevel level, BlockPos pos) {
        IColony colony = IColonyManager.getInstance().getClosestColony(level, pos);
        if (colony == null) {
            return null;
        }
        int lodgeLevel = 0;
        for (IBuilding building : colony.getServerBuildingManager().getBuildings().values()) {
            if (building instanceof BuildingDragonHunterLodge) {
                lodgeLevel = Math.max(lodgeLevel, building.getBuildingLevel());
            }
        }
        if (lodgeLevel <= 0) {
            return null;
        }
        return new Guard(colony, lodgeLevel, lodgeLevel * Config.BUFFER_PER_LEVEL.get());
    }

    private static boolean inColony(ServerLevel level, IColony colony, BlockPos pos) {
        // Never load chunks just to answer this.
        return level.hasChunkAt(pos) && colony.isCoordInColony(level, pos);
    }

    private static void scare(ServerLevel level, DragonBaseEntity dragon, Guard guard, CompoundTag data, long now) {
        Vec3 center = Vec3.atCenterOf(guard.colony().getCenter());
        Vec3 away = new Vec3(dragon.getX() - center.x, 0, dragon.getZ() - center.z);
        if (away.lengthSqr() < 1) {
            float angle = dragon.getRandom().nextFloat() * Mth.TWO_PI;
            away = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
        }
        away = away.normalize();
        double distance = guard.buffer() + Config.FLEE_DISTANCE.get();
        double y = Math.max(dragon.getY(), center.y) + 25;

        data.putLong(SCARED_UNTIL, now + Config.SCARED_SECONDS.get() * 20L);
        data.putDouble(FLEE_X, dragon.getX() + away.x * distance);
        data.putDouble(FLEE_Y, y);
        data.putDouble(FLEE_Z, dragon.getZ() + away.z * distance);

        // The lodge's bell rings out.
        level.playSound(null, dragon.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 4.0F, 0.6F);
        DragonProofColonies.LOGGER.debug("Dragon {} scared away from colony {}", dragon.getStringUUID(), guard.colony().getID());

        keepFleeing(dragon, data);
    }

    private static void keepFleeing(DragonBaseEntity dragon, CompoundTag data) {
        Vec3 flee = new Vec3(data.getDouble(FLEE_X), data.getDouble(FLEE_Y), data.getDouble(FLEE_Z));

        dragon.setTarget(null);
        dragon.setLastHurtByMob(null);
        dragon.setBreathingFire(false);
        dragon.burningTarget = null;

        if (!dragon.isFlying() && !dragon.isHovering() && dragon.isAllowedToTriggerFlight()) {
            dragon.setHovering(true);
        }
        if (dragon.isFlying() || dragon.isHovering()) {
            dragon.flightManager.setFlightTarget(flee);
        } else if (dragon.tickCount % CHECK_INTERVAL == 0) {
            dragon.getNavigation().moveTo(flee.x, dragon.getY(), flee.z, 1.5);
        }
    }
}
