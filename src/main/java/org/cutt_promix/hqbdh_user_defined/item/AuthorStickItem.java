package org.cutt_promix.hqbdh_user_defined.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.cutt_promix.hqbdh_user_defined.client.SelectionHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AuthorStickItem extends BlockItem {

    public AuthorStickItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.section_hand")
                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.rotate")
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.shape")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.section_selection")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.press_v")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.select_two")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.convert")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.author_stick.placeable")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    public static void onItemChange(Player player, ItemStack oldStack, ItemStack newStack) {
        if (oldStack.getItem() instanceof AuthorStickItem &&
                !(newStack.getItem() instanceof AuthorStickItem)) {
            if (player.level().isClientSide()) {
                SelectionHandler.exitSelectionMode(player);
            }
        }
    }
}
