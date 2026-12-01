package com.dragonproofcolonies.mixin;

import com.dragonproofcolonies.ColonyGuard;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Ice and Fire routes every block a dragon breathes on or hits with a fireball
 * through IafDragonDestructionManager. Each block change there is either
 * Level#destroyBlock (blasting blocks away) or Level#setBlockAndUpdate (charring,
 * freezing, placing fire and ice spikes). Both are wrapped here; inside a colony
 * the change is skipped. Damage to players and mobs is untouched.
 *
 * method = "*" also covers the lambdas the manager uses to loop over blocks.
 */
@Pseudo
@Mixin(targets = "com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager")
public abstract class IafDragonDestructionManagerMixin {

    @WrapOperation(
            method = "*",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private static boolean dragonproofcolonies$guardDestroy(Level level, BlockPos pos, boolean dropBlock,
                                                            Operation<Boolean> original) {
        if (ColonyGuard.isProtected(level, pos)) {
            return false;
        }
        return original.call(level, pos, dropBlock);
    }

    @WrapOperation(
            method = "*",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean dragonproofcolonies$guardSet(Level level, BlockPos pos, BlockState state,
                                                        Operation<Boolean> original) {
        if (ColonyGuard.isProtected(level, pos)) {
            return false;
        }
        return original.call(level, pos, state);
    }
}
