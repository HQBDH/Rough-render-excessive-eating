package org.cutt_promix.hqbdh_user_defined.network;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.cutt_promix.hqbdh_user_defined.client.SelectionHandler;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

import java.util.function.Supplier;

public class ToggleSelectionModePacket {

    public ToggleSelectionModePacket() {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public static ToggleSelectionModePacket decode(FriendlyByteBuf buf) {
        return new ToggleSelectionModePacket();
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();

        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;

            boolean holdingStick = player.getMainHandItem().getItem() == ModItems.AUTHOR_STICK.get() ||
                    player.getOffhandItem().getItem() == ModItems.AUTHOR_STICK.get();

            if (!holdingStick) {
                return;
            }

            SelectionHandler.toggleSelectionMode(player);
            boolean newState = SelectionHandler.isInSelectionMode(player);

            ModNetworking.sendToPlayer(new SelectionModeStatePacket(newState), player);

            if (newState) {
                player.displayClientMessage(
                        Component.translatable("message.hqbdh_user_defined.selection_mode.on")
                                .withStyle(ChatFormatting.GREEN),
                        true
                );
            } else {
                player.displayClientMessage(
                        Component.translatable("message.hqbdh_user_defined.selection_mode.off")
                                .withStyle(ChatFormatting.RED),
                        true
                );
            }
        });

        context.setPacketHandled(true);
    }
}
