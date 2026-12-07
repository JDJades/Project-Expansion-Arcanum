package com.wjx.forge.projectexa.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wjx.forge.projectexa.util.EmcSearchRange;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.utils.EMCHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TransmutationInventory.class, remap = false)
public abstract class TransmutationEmcSearchMixin {
    @Shadow public String filter;
    @Unique private EmcSearchRange projectexa$emcRange;

    @Inject(method = "updateClientTargets", at = @At("HEAD"))
    private void projectexa$parseEmcSearch(CallbackInfo ci) {
        projectexa$emcRange = EmcSearchRange.parse(filter);
    }

    @WrapOperation(method = "updateClientTargets", at = @At(value = "INVOKE",
            target = "Lmoze_intel/projecte/gameObjs/container/inventory/TransmutationInventory;doesItemMatchFilter(Lmoze_intel/projecte/api/ItemInfo;)Z"))
    private boolean projectexa$matchEmc(TransmutationInventory inventory, ItemInfo info, Operation<Boolean> original) {
        return projectexa$emcRange == null ? original.call(inventory, info)
                : projectexa$emcRange.contains(EMCHelper.getEmcValue(info));
    }

    @WrapOperation(method = "updateClientTargets", at = @At(value = "INVOKE",
            target = "Lmoze_intel/projecte/api/capabilities/IKnowledgeProvider;hasKnowledge(Lmoze_intel/projecte/api/ItemInfo;)Z"))
    private boolean projectexa$matchLockedEmc(IKnowledgeProvider provider, ItemInfo info, Operation<Boolean> original) {
        return (projectexa$emcRange == null || projectexa$emcRange.contains(EMCHelper.getEmcValue(info)))
                && original.call(provider, info);
    }
}
