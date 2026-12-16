package com.wjx.neoforge.projectexa.mixin;

import com.wjx.neoforge.projectexa.commands.CommandReloadEMC;
import moze_intel.projecte.network.commands.RemoveEmcCMD;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Supplier;

@Mixin(RemoveEmcCMD.class)
public class RemoveEMCCMDMixin {
    @ModifyArg(
        method = "removeEmc(Lcom/mojang/brigadier/context/CommandContext;Lmoze_intel/projecte/api/nss/NSSItem;)I",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/CommandSourceStack;sendSuccess(Ljava/util/function/Supplier;Z)V", ordinal = 1),
        index = 0,
        remap = false
    )
    private static Supplier<Component> pex$removeEmc(Supplier<Component> original) {
        return CommandReloadEMC.reloadNotice(original);
    }
}
