package com.wjx.neoforge.projectexa.mixin;

import com.wjx.neoforge.projectexa.util.EmcResetPreview;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.emc.EMCMappingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EMCMappingHandler.class, remap = false)
public abstract class EmcPreviewLookupMixin {
    @Inject(method = "getStoredEmcValue", at = @At("HEAD"), cancellable = true)
    private static void projectexa$previewValue(ItemInfo item, CallbackInfoReturnable<Long> callback) {
        var values = EmcResetPreview.activeValues();
        if (values != null) {
            callback.setReturnValue(values.getLong(item));
        }
    }

    @Inject(method = "hasEmcValue", at = @At("HEAD"), cancellable = true)
    private static void projectexa$previewContains(ItemInfo item, CallbackInfoReturnable<Boolean> callback) {
        var values = EmcResetPreview.activeValues();
        if (values != null) {
            callback.setReturnValue(values.containsKey(item));
        }
    }
}
