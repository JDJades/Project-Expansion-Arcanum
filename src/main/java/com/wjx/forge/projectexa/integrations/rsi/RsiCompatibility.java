package com.wjx.forge.projectexa.integrations.rsi;

import com.wjx.forge.projectexa.Main;
import net.minecraftforge.fml.ModList;

public final class RsiCompatibility {
    private RsiCompatibility() {}

    public static boolean isAvailable() {
        return Availability.SUPPORTED;
    }

    public static void registerAutoEatFoodSourceIfAvailable() {
        if (hasOptionalApi("RSIAutoEatFoodSources")) RsiEmcFoodSource.register();
    }

    public static void registerContainerTransferProcessorIfAvailable() {
        if (hasOptionalApi("transfer.RSIContainerTransferProcessors")) RsiBulkTransferTransmutation.register();
    }

    private static boolean hasOptionalApi(String className) {
        try {
            Class.forName("com.huanghuang.rsintegration.api." + className, false,
                    RsiCompatibility.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError unavailable) {
            return false;
        }
    }

    private static final class Availability {
        private static final boolean SUPPORTED = detect();

        private static boolean detect() {
            if (!ModList.get().isLoaded("rs_integration")) return false;
            try {
                ClassLoader loader = RsiCompatibility.class.getClassLoader();
                Class.forName("com.huanghuang.rsintegration.api.RSICraftingMaterialSources", false, loader);
                Class.forName("com.huanghuang.rsintegration.api.RSIItemRetrieval", false, loader);
                return true;
            } catch (ClassNotFoundException | LinkageError failure) {
                Main.Logger.warn("Could not load the RSI crafting or item retrieval API", failure);
                return false;
            }
        }
    }
}
