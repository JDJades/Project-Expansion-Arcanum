package com.wjx.neoforge.projectexa.mixin;

import moze_intel.projecte.api.components.IDataComponentProcessor;
import moze_intel.projecte.emc.components.DataComponentManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(value = DataComponentManager.class, remap = false)
public interface DataComponentManagerAccessor {
    @Accessor("processors")
    static List<IDataComponentProcessor> projectexa$getProcessors() {
        throw new AssertionError();
    }
}
