package org.cutt_promix.hqbdh_user_defined.network;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.cutt_promix.hqbdh_user_defined.client.SelectionHandler;

import java.util.function.Supplier;

/**
 * 服务端 -> 客户端：同步框选模式状态
 * 这个是特殊框选服务端和客户端联系的
 */

public class SelectionModeStatePacket {

    private final boolean inSelectionMode;

    public SelectionModeStatePacket(boolean inSelectionMode) {
        this.inSelectionMode = inSelectionMode;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(inSelectionMode);
    }

    public static SelectionModeStatePacket decode(FriendlyByteBuf buf) {
        return new SelectionModeStatePacket(buf.readBoolean());
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();

        context.enqueueWork(() -> {
            // 使用DistExecutor确保只在客户端执行
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                Player player = Minecraft.getInstance().player;
                if (player != null) {
                    SelectionHandler.setSelectionMode(player, inSelectionMode);
                }
            });
        });

        context.setPacketHandled(true);
    }
}
