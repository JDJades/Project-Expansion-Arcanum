package com.wjx.forge.projectexa.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;

public final class Config {
    public static final ForgeConfigSpec.Builder Builder = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec Spec;
    public static final ForgeConfigSpec.ConfigValue<Integer> tickDelay = option("tick_delay", "The delay between mod operations (in ticks, default 20) - this will slightly effect the amount of emc generated via rounding - increase if you're noticing lag").defineInRange("tickDelay", 20, 1, 200);
    public static final ForgeConfigSpec.ConfigValue<Boolean> formatEMC = option("format_emc", "If EMC should be formatted as M/B/T/etc").define("formatEMC", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> fullNumberNames = option("full_number_names", "If full number names (Million/Billion/Trillion) should be used instead of abbreviations").define("fullNumberNames", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> emcDisplay = option("emc_display", "Displays your current emc and gained emc per second in the top left corner.").define("emcDisplay", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> notifyCommandChanges = option("notify_command_changes", "Notify users when something is changed about them via commands.").define("notifyCommandChanges", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> notifyKnowledgeBookGains = option("notify_knowledge_book_changes", "Tell users the list of items they gained when using a knowledge book.").define("notifyKnowledgeBookGains", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> limitEmcLinkVendor = option("limit_emc_link_vendor", "If EMC Link Right-Click functionality should be Limited by Tier or Not.").define("limitEmcLinkVendor", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> enableFluidEfficiency = option("enable_fluid_efficiency", "If fluid efficiency should be enabled.").define("enableFluidEfficiency", true);
    public static final ForgeConfigSpec.ConfigValue<Integer> transmutationInterfaceItemCount = option("transmutation_interface_item_count", "Maximum item count per item type exposed through Forge item handlers by a transmutation interface.").defineInRange("transmutationInterfaceItemCount", Integer.MAX_VALUE, 1, Integer.MAX_VALUE);
    public static final ForgeConfigSpec.LongValue transmutationInterfaceAe2ItemCount = option("transmutation_interface_ae2_item_count", "Maximum item count per item type exposed through native AE2 storage by a transmutation interface.").defineInRange("transmutationInterfaceAe2ItemCount", Long.MAX_VALUE, 1L, Long.MAX_VALUE);
    public static final ForgeConfigSpec.ConfigValue<Double> collectorMultiplier = option("collector_multiplier", "Multiplies the output of Collectors.").defineInRange("collectorMultiplier", 1.0D, 0.1D, 50D);
    public static final ForgeConfigSpec.ConfigValue<Double> emcLinkItemLimitMultiplier = option("emc_link_item_limit_multiplier", "Multiplies the item limit of EMC Links.").defineInRange("emcLinkItemLimitMultiplier", 1.0D, 0.1D, 50D);
    public static final ForgeConfigSpec.ConfigValue<Double> emcLinkFluidLimitMultiplier = option("emc_link_fluid_limit_multiplier", "Multiplies the fluid limit of EMC Links.").defineInRange("emcLinkFluidLimitMultiplier", 1.0D, 0.1D, 50D);
    public static final ForgeConfigSpec.ConfigValue<Double> emcLinkEMCLimitMultiplier = option("emc_link_emc_limit_multiplier", "Multiplies the emc limit of EMC Links.").defineInRange("emcLinkEMCLimitMultiplier", 1.0D, 0.1D, 50D);
    public static final ForgeConfigSpec.ConfigValue<Double> powerflowerMultiplier = option("powerflower_multiplier", "Multiplies the output of Power Flowers.").defineInRange("powerflowerMultiplier", 1.0D, 0.1D, 50D);
    public static final ForgeConfigSpec.ConfigValue<Double> relayBonusMultiplier = option("relay_bonus_multiplier", "Multiplies the bonus of Relays.").defineInRange("relayBonusMultiplier", 1.0D, 0.1D, 50D);
    public static final ForgeConfigSpec.ConfigValue<Double> relayTransferMultiplier = option("relay_transfer_multiplier", "Multiplies the transfer limit of Relays.").defineInRange("relayTransferMultiplier", 1.0D, 0.1D, 50D);
    public static final ForgeConfigSpec.ConfigValue<Integer> infiniteFuelCost = option("infinite_fuel_cost", "The cost of using the infinite fuel item.").defineInRange("infiniteFuelCost", 128, 1, Integer.MAX_VALUE);
    public static final ForgeConfigSpec.ConfigValue<Integer> infiniteFuelBurnTime = option("infinite_fuel_burn_time", "The ticks each usage of the infinite fuel item will give.").defineInRange("infiniteFuelBurnTime", 1600, 1, Integer.MAX_VALUE);
    public static final ForgeConfigSpec.ConfigValue<Integer> infiniteSteakCost = option("infinite_steak_cost", "The cost of using the infinite steak item.").defineInRange("infiniteSteakCost", 64, 1, Integer.MAX_VALUE);
    public static final ForgeConfigSpec.ConfigValue<Boolean> persistEnchantedBooksOnly = option("persist_enchanted_books_only", "If ProjectE's processors.EnchantmentProcessor.persistent option should only include enchanted books.").define("persistEnchantedBooksOnly", false);
    public static final ForgeConfigSpec.ConfigValue<Boolean> protectEnchantedShiftTransfers = option("protect_enchanted_shift_transfers", "Shift-clicking enchanted items in a ProjectE transmutation table, transmutation tablet, or Arcane Transmutation Tablet stores them in the Klein Star input slots. Items that do not fit stay in the player inventory. Hold Space while Shift-clicking to bypass this protection for that click. During RSI bulk transfer, enchanted items skip EMC conversion and follow the selected transfer route. This server setting is synchronized to clients.").define("protectEnchantedShiftTransfers", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> enableLearnedTooltip = option("enable_learned_tooltip", "If a tooltip should be shown on items which can be learned, denoting if the item has been learned or not. Note: ProjectE's client.shiftEmcToolTips applies to this.").define("enableLearnedTooltip", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> alchemicalCollectionSound = option("alchemical_collection_sound", "If a sound should be played when something is collected with Alchemical Collection.").define("alchemicalCollectionSound", true);
    private static final ForgeConfigSpec.ConfigValue<String> editOthersAlchemicalBooks = option("edit_others_alchemical_books", "If players should be allowed to edit books bound to other players. A player is considered to be \"OP\" when they have an op level of 2 or greater. Allowed values: DISABLED, OP_ONLY, ENABLED").define("editOthersAlchemicalBooks", AlchemicalBookEditLevel.DISABLED.name());
    public static final ForgeConfigSpec.ConfigValue<Boolean> zeroEmcFluidsAreFree = option("zero_emc_fluids_are_free", "If fluids which end their calculations at zero emc should be returned as free.").define("zeroEmcFluidsAreFree", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> enableCollectorOptimizations = option("enable_collector_optimizations", "If optimizations (ticking only once per second) should be enabled for collectors. This will make them process at most one item each second.").define("enableCollectorOptimizations", false);
    public static final ForgeConfigSpec.ConfigValue<Boolean> enableStoneTableWhitelist = option("enable_stone_table_whitelist", "If false, ignore the projectexa:stone_table_whitelist item tag. If true, only items in that tag can be placed in the Stone Table.").define("enableStoneTableWhitelist", false);
    public static final ForgeConfigSpec.ConfigValue<Integer> compactSunBonus = option("compact_sun_bonus", "The bonus (multiplicative) the compact sun block should give. Set to 0 to disable.").define("compactSunBonus", 10);
    public static final ForgeConfigSpec.ConfigValue<Boolean> sunMultiplierPriceCompensation = option("sun_multiplier_price_compensation", "Enable determining the sun bonus mutiplier via the difference in emc price between the final power flower and the compact sun block, rounded up to the next 10. In normal gameplay this is ~33x, so a 40x multiplier. If either block has no emc value or the multiplier is lower than compactSunBonus, that value will be used instead.").define("sunMultiplierPriceCompensation", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> finalStarCopyAnyItem = option("final_star_copy_any_item", "If false, the Final Star will only copy items with an EMC value.").define("finalStarCopyAnyItem", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> finalStarCopyNBT = option("final_star_copy_nbt", "If false, the Final Star will remove ordinary item NBT when copying items. ProjectE's NBT whitelist is preserved.").define("finalStarCopyNBT", false);
    public static final ForgeConfigSpec.ConfigValue<Integer> finalStarUpdateInterval = option("final_star_update_interval", "How often the Final Star checks for dropped items, in ticks. Set to 0 to disable item copying.").defineInRange("finalStarUpdateInterval", 20, 0, Integer.MAX_VALUE);
    public static final ForgeConfigSpec.ConfigValue<Boolean> persistentNbtEmcFallback = option("persistent_nbt_emc_fallback", "If an item whose exact NBT has no EMC value should fall back to the value registered for its persistent NBT form (the form stored in transmutation knowledge) before falling back to the bare item. Required for mods that keep the item identity in NBT, such as TACZ guns, ammunition and attachments.").define("persistentNbtEmcFallback", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> enableWorldEmcPick = option("enable_world_emc_pick", "Allow players carrying an Arcane Transmutation Tablet to transmute missing blocks using pick block. Server setting; synchronized to clients.").define("enableWorldEmcPick", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> enableJeiEmcRetrieval = option("enable_jei_emc_retrieval", "Allow players carrying an Arcane Transmutation Tablet to transmute learned items through JEI, including the RSI middle-click fallback. Server setting; synchronized to clients.").define("enableJeiEmcRetrieval", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> rsiCraftingAutoLearn = option("rsi_crafting_auto_learn", "Automatically learn the actual intermediate and final products of a successful RSI recursive craft while carrying an Arcane Transmutation Tablet. Only items with a positive EMC value can be learned.").define("rsiCraftingAutoLearn", true);
    public static final ForgeConfigSpec.ConfigValue<Boolean> rsiBulkTransferAutoTransmute = option(
            "rsi_bulk_transfer_auto_transmute",
            "When a player carries an Arcane Transmutation Tablet, convert eligible items to EMC before RSI bulk transfer. "
                    + "Other items follow the selected route. Hold Shift to skip this conversion or Space to bypass "
                    + "protectEnchantedShiftTransfers for one transfer. The server controls this setting.")
            .define("rsi_bulk_transfer_auto_transmute", true);
    static { Spec = Builder.build(); }

    private static ForgeConfigSpec.Builder option(String name, String comment) {
        return Builder.translation("gui.projectexa.config." + name).comment(comment);
    }

    public static AlchemicalBookEditLevel editOthersAlchemicalBooks() {
        try {
            return AlchemicalBookEditLevel.valueOf(editOthersAlchemicalBooks.get().toUpperCase());
        } catch (IllegalArgumentException ignore) {
            LogManager.getLogger(Config.class).printf(Level.WARN, "Invalid value for editOthersAlchemicalBooks: %. Defaulting to %s", editOthersAlchemicalBooks.get(), AlchemicalBookEditLevel.DISABLED.name());
            editOthersAlchemicalBooks.set(AlchemicalBookEditLevel.DISABLED.name());
            return AlchemicalBookEditLevel.DISABLED;
        }
    }

    public enum AlchemicalBookEditLevel {
        DISABLED,
        OP_ONLY,
        ENABLED
    }

}
