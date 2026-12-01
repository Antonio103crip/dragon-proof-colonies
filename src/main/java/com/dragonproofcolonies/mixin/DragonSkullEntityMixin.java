package com.dragonproofcolonies.mixin;

import com.dragonproofcolonies.trophy.Trophies;
import com.iafenvoy.iceandfire.entity.DragonSkullEntity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A DragonSkullEntity on display at a trophy block must not break: Ice and Fire would drop its
 * item, while the real item already lives in the trophy block. Only /kill-style damage gets through.
 */
@Mixin(DragonSkullEntity.class)
public abstract class DragonSkullEntityMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void dragonproofcolonies$keepTrophy(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Trophies.isDisplay((Entity) (Object) this) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(false);
        }
    }
}
