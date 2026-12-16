package com.wjx.neoforge.projectexa.util;

import com.wjx.neoforge.projectexa.mixin.EmcMappingHandlerAccessor;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NSSFake;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.config.CustomEMCParser;
import moze_intel.projecte.config.MappingConfig;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.emc.SimpleGraphMapper;
import moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic;
import moze_intel.projecte.emc.collector.LongToBigFractionCollector;
import moze_intel.projecte.emc.generator.BigFractionToLongGenerator;
import moze_intel.projecte.emc.mappers.CustomEMCMapper;
import moze_intel.projecte.emc.pregenerated.PregeneratedEMC;
import moze_intel.projecte.shaded.org.apache.commons.math3.fraction.BigFraction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class EmcResetPreview {
    private static final ThreadLocal<Object2LongMap<ItemInfo>> ACTIVE_VALUES = new ThreadLocal<>();

    private EmcResetPreview() {}

    public static long calculate(MinecraftServer server, ItemStack target, NSSItem skippedOverride) {
        // Keep both the initially empty lookup and the preview values local to this remap.
        // The live EMC table, custom entries and remap events must stay untouched.
        ACTIVE_VALUES.set(Object2LongMaps.emptyMap());
        try {
            ACTIVE_VALUES.set(generate(server, skippedOverride));
            return IEMCProxy.INSTANCE.getValue(target);
        } finally {
            ACTIVE_VALUES.remove();
            NSSFake.resetNamespace();
        }
    }

    public static @Nullable Object2LongMap<ItemInfo> activeValues() {
        return ACTIVE_VALUES.get();
    }

    private static Object2LongMap<ItemInfo> generate(MinecraftServer server, NSSItem skippedOverride) {
        var registries = server.registryAccess();
        var pregenerated = PregeneratedEMC.read(registries, ProjectEConfig.CONFIG_DIR.resolve("pregenerated_emc.json"),
                MappingConfig.usePregenerated());
        if (pregenerated.isPresent()) {
            return pregenerated.get();
        }

        var graph = new SimpleGraphMapper<NormalizedSimpleStack, BigFraction, HiddenBigFractionArithmetic>(
                new HiddenBigFractionArithmetic());
        var collector = new LongToBigFractionCollector<>(graph);
        var resources = server.getServerResources();
        for (var mapper : EmcMappingHandlerAccessor.projectexa$getMappers()) {
            if (!MappingConfig.isEnabled(mapper)) continue;
            if (mapper.getClass() == CustomEMCMapper.class) {
                addCustomValues(collector, skippedOverride);
            } else {
                mapper.addMappings(collector, resources.managers(), registries, resources.resourceManager());
            }
        }
        collector.finishCollection(registries);
        return EmcMappingHandlerAccessor.projectexa$filterEMCMap(new BigFractionToLongGenerator<>(graph).generateValues());
    }

    private static void addCustomValues(IMappingCollector<NormalizedSimpleStack, Long> collector, NSSItem skippedOverride) {
        for (var entry : CustomEMCParser.currentEntries.entries().object2LongEntrySet()) {
            if (!entry.getKey().equals(skippedOverride)) {
                entry.getKey().forSelfAndEachElement(item -> collector.setValueBefore(item, entry.getLongValue()));
            }
        }
    }
}
