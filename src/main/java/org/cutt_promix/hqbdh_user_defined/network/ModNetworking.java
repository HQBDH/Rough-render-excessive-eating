package org.cutt_promix.hqbdh_user_defined.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
//发送注册的网络数据包
public class ModNetworking {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Hqbdh_user_defined.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private static int nextId() {
        return packetId++;
    }

    /**
     * 注册所有网络包 - 在主类的构造函数中调用
     */
    public static void register() {
        // 客户端 -> 服务端：切换框选模式
        CHANNEL.messageBuilder(ToggleSelectionModePacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ToggleSelectionModePacket::decode)
                .encoder(ToggleSelectionModePacket::encode)
                .consumerMainThread(ToggleSelectionModePacket::handle)
                .add();

        // 客户端 -> 服务端：应用特殊模式到区域
        CHANNEL.messageBuilder(ApplySpecialModePacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ApplySpecialModePacket::decode)
                .encoder(ApplySpecialModePacket::encode)
                .consumerMainThread(ApplySpecialModePacket::handle)
                .add();

        // 服务端 -> 客户端：同步框选模式状态
        CHANNEL.messageBuilder(SelectionModeStatePacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SelectionModeStatePacket::decode)
                .encoder(SelectionModeStatePacket::encode)
                .consumerMainThread(SelectionModeStatePacket::handle)
                .add();
        //油状态飞行网络包
        CHANNEL.messageBuilder(OilFlyingSyncPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(OilFlyingSyncPacket::new)
                .encoder(OilFlyingSyncPacket::toBytes)
                .consumerMainThread(OilFlyingSyncPacket::handle)
                .add();
    }

    /**
     * 发送包到服务端
     */
    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    /**
     * 发送包到指定玩家
     */
    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    /**
     * 发送包到所有玩家
     */
    public static <MSG> void sendToAllPlayers(MSG message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }
}
