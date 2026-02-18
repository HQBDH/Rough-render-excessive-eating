package org.cutt_promix.hqbdh_user_defined.network;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 油效果飞行状态同步包
 * 服务端 -> 客户端：同步飞行状态
 */
public class OilFlyingSyncPacket {

    private final boolean mayFly;
    private final boolean isFlying;
    private final boolean isOilFlying;

    public OilFlyingSyncPacket(boolean mayFly, boolean isFlying, boolean isOilFlying) {
        this.mayFly = mayFly;
        this.isFlying = isFlying;
        this.isOilFlying = isOilFlying;
    }

    // 从网络缓冲区读取
    public OilFlyingSyncPacket(FriendlyByteBuf buf) {
        this.mayFly = buf.readBoolean();
        this.isFlying = buf.readBoolean();
        this.isOilFlying = buf.readBoolean();
    }

    // 写入网络缓冲区
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(mayFly);
        buf.writeBoolean(isFlying);
        buf.writeBoolean(isOilFlying);
    }

    // 处理包（客户端）
    public boolean handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            // 在客户端线程执行
            handleClient();
        });
        context.setPacketHandled(true);
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    private void handleClient() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        // 同步飞行状态
        player.getAbilities().mayfly = this.mayFly;
        player.getAbilities().flying = this.isFlying;

        // 同步油效果飞行标记
        if (this.isOilFlying) {
            player.getPersistentData().putBoolean("OilFlying", true);
        } else {
            player.getPersistentData().remove("OilFlying");
        }
    }
}
