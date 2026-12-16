package com.wjx.neoforge.projectexa.mixin;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.emc.EMCMappingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(value = EMCMappingHandler.class, remap = false)
public interface EmcMappingHandlerAccessor {
    @Invoker("filterEMCMap")
    static Object2LongMap<ItemInfo> projectexa$filterEMCMap(Object2LongMap<NormalizedSimpleStack> values) {
        throw new AssertionError();
    }

    @Accessor("mappers")
    static List<IEMCMapper<NormalizedSimpleStack, Long>> projectexa$getMappers() {
        throw new AssertionError();
    }
}
