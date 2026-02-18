package org.cutt_promix.hqbdh_user_defined.util;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * 营火配方处理工具类,封装复用的
 */
public class CampfireCookingHelper {

    /**
     * 获取物品的营火烹饪配方
     */
    public static Optional<CampfireCookingRecipe> getCampfireRecipe(Level level, ItemStack input) {
        if (level == null || input.isEmpty()) {
            return Optional.empty();
        }
        Container container = new SimpleContainer(input);
        return level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, container, level);
    }

    /**
     * 检查物品是否有营火配方
     */
    public static boolean hasCampfireRecipe(Level level, ItemStack input) {
        return getCampfireRecipe(level, input).isPresent();
    }

    /**
     * 获取烹饪结果
     */
    public static ItemStack getCookingResult(Level level, ItemStack input) {
        return getCampfireRecipe(level, input)
                .map(recipe -> recipe.getResultItem(level.registryAccess()).copy())
                .orElse(ItemStack.EMPTY);
    }

    /**
     * 获取烹饪时间
     */
    public static int getCookingTime(Level level, ItemStack input) {
        return getCampfireRecipe(level, input)
                .map(CampfireCookingRecipe::getCookingTime)
                .orElse(0);
    }
}
