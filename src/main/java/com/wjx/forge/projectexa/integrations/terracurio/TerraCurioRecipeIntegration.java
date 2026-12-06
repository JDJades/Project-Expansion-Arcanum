package com.wjx.forge.projectexa.integrations.terracurio;

import com.wjx.forge.projectexa.util.Util;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.fml.ModList;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/** Uses the server recipe, never client-provided item stacks or counts. */
public final class TerraCurioRecipeIntegration {
    private TerraCurioRecipeIntegration() { }

    public static void transmute(ServerPlayer player, ResourceLocation recipeTypeId, ResourceLocation recipeId) {
        if (player.getServer() == null || recipeTypeId == null || recipeId == null
                || !"workshop_type".equals(recipeTypeId.getPath())
                || !("confluence".equals(recipeTypeId.getNamespace()) && ModList.get().isLoaded("confluence")
                || "terra_curio".equals(recipeTypeId.getNamespace()) && ModList.get().isLoaded("terra_curio"))) return;
        Recipe<?> recipe = player.getServer().getRecipeManager().getRecipes().stream()
                .filter(entry -> entry.getId().equals(recipeId)
                        && recipeTypeId.equals(BuiltInRegistries.RECIPE_TYPE.getKey(entry.getType())))
                .findFirst().orElse(null);
        IKnowledgeProvider provider = Util.getKnowledgeProvider(player);
        if (recipe == null || provider == null) return;

        List<ItemStack> inventory = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            inventory.add(player.getInventory().getItem(i).copy());
        }
        TransmutationInventory transmutation = new TransmutationInventory(player);
        BigInteger available = transmutation.getAvailableEmc();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            ItemStack[] options = ingredient.getItems();
            if (options.length != 1 || options[0].isEmpty()) continue;
            ItemStack target = options[0];
            int missing = target.getCount();
            for (ItemStack stack : inventory) {
                if (!stack.isEmpty() && ItemStack.isSameItem(stack, target)
                        && (!target.hasTag() || ItemStack.isSameItemSameTags(stack, target))) {
                    int taken = Math.min(missing, stack.getCount());
                    stack.shrink(taken);
                    missing -= taken;
                    if (missing == 0) break;
                }
            }
            if (missing <= 0) continue;
            ItemStack clean = Util.cleanStack(target);
            long value = clean.isEmpty() ? 0 : IEMCProxy.INSTANCE.getValue(clean);
            if (value <= 0 || !provider.hasKnowledge(clean)
                    || (target.hasTag() && !ItemStack.isSameItemSameTags(clean, target))) continue;
            BigInteger cost = BigInteger.valueOf(value).multiply(BigInteger.valueOf(missing));
            if (available.compareTo(cost) < 0) continue;
            transmutation.removeEmc(cost);
            available = available.subtract(cost);
            while (missing > 0) {
                int count = Math.min(missing, clean.getMaxStackSize());
                Util.returnToInventory(player.getInventory(), player, clean.copyWithCount(count), true);
                missing -= count;
            }
        }
    }
}
