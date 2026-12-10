package com.wjx.forge.projectexa.mixin;

import appeng.api.stacks.AEKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "appeng.api.stacks.VariantCounter", remap = false)
public abstract class Ae2StorageCountMixin {
    @Shadow
    public abstract long get(AEKey key);

    @ModifyVariable(
            method = "add(Lappeng/api/stacks/AEKey;J)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private long projectexa$capStockIncrease(long amount, AEKey key) {
        if (amount <= 0) {
            return amount;
        }

        // Several storage providers can contribute to the same signed long total.
        long current = get(key);
        if (current > Long.MAX_VALUE - amount) {
            return Long.MAX_VALUE - current;
        }
        return amount;
    }
}
