package com.wjx.forge.projectexa.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.wjx.forge.projectexa.integrations.forgematica.ForgematicaPrinterGuide;
import com.wjx.forge.projectexa.integrations.forgematica.ForgematicaPrinterSupply;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.guides.Guide;
import me.aleksilassila.litematica.printer.guides.placement.PlacementGuide;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.aleksilassila.litematica.printer.Printer", remap = false)
public abstract class ForgematicaPrinterMixin {
    @Shadow @Final public LocalPlayer player;
    @Unique private final ForgematicaPrinterSupply projectexa$supply = new ForgematicaPrinterSupply();

    @Inject(method = "onGameTick", at = @At(value = "INVOKE",
            target = "Lme/aleksilassila/litematica/printer/Printer;getReachablePositions()Ljava/util/List;"), remap = false)
    private void projectexa$beginScan(CallbackInfoReturnable<Boolean> callback) {
        projectexa$supply.begin(player);
    }

    @WrapOperation(method = "onGameTick", at = @At(value = "INVOKE",
            target = "Lme/aleksilassila/litematica/printer/guides/Guide;canExecute(Lnet/minecraft/client/player/LocalPlayer;)Z"), remap = false)
    private boolean projectexa$checkMaterial(Guide guide, LocalPlayer player, Operation<Boolean> original,
                                             @Local SchematicBlockState state) {
        if (guide instanceof PlacementGuide && projectexa$supply.waitingForPlacement(state)) return false;
        boolean ready = original.call(guide, player);
        if (ready && guide instanceof PlacementGuide) {
            projectexa$supply.queuedPlacement(state);
        } else if (!ready && guide instanceof ForgematicaPrinterGuide printerGuide) {
            projectexa$supply.consider(printerGuide, player, state.blockPos);
        }
        return ready;
    }

    // Only the final return means a complete scan found no action with real inventory slots.
    @Inject(method = "onGameTick", at = @At("TAIL"), remap = false)
    private void projectexa$supplyMissingMaterial(CallbackInfoReturnable<Boolean> callback) {
        projectexa$supply.finish();
    }
}
