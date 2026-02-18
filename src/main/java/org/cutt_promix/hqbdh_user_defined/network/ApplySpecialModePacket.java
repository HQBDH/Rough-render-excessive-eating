package org.cutt_promix.hqbdh_user_defined.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;
import org.cutt_promix.hqbdh_user_defined.block.KaojiaZongBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 客户端 -> 服务端：将选定区域的烤架转为特殊模式
 * 这个是将烤架经过完整特殊化的
 */
public class ApplySpecialModePacket {

    private final BlockPos pos1;
    private final BlockPos pos2;

    public ApplySpecialModePacket(BlockPos pos1, BlockPos pos2) {
        this.pos1 = pos1;
        this.pos2 = pos2;
    }

    /**
     * 编码
     */
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos1);
        buf.writeBlockPos(pos2);
    }

    /**
     * 解码
     */
    public static ApplySpecialModePacket decode(FriendlyByteBuf buf) {
        BlockPos pos1 = buf.readBlockPos();
        BlockPos pos2 = buf.readBlockPos();
        return new ApplySpecialModePacket(pos1, pos2);
    }

    /**
     * 处理
     */
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();

        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;

            Level level = player.level();

            // 验证Y坐标相同
            if (pos1.getY() != pos2.getY()) {
                return;
            }

            // 验证距离不要太远（防止恶意包）
            double distance = pos1.distSqr(pos2);
            if (distance > 10000) { // 最大100格
                return;
            }

            // 计算区域范围
            int minX = Math.min(pos1.getX(), pos2.getX());
            int maxX = Math.max(pos1.getX(), pos2.getX());
            int minZ = Math.min(pos1.getZ(), pos2.getZ());
            int maxZ = Math.max(pos1.getZ(), pos2.getZ());
            int y = pos1.getY();

            List<BlockPos> kaojiaPositions = new ArrayList<>();

            // 第一步：收集所有烤架位置并设为特殊模式
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos checkPos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(checkPos);

                    if (state.getBlock() instanceof KaojiaZongBlock) {
                        // 设置为特殊模式
                        level.setBlock(checkPos, state.setValue(KaojiaZongBlock.SPECIAL, true), 2);
                        kaojiaPositions.add(checkPos);
                    }
                }
            }

            // 第二步：更新所有烤架的形状
            for (BlockPos updatePos : kaojiaPositions) {
                BlockState state = level.getBlockState(updatePos);
                if (state.getBlock() instanceof KaojiaZongBlock kaojiaBlock) {
                    // 触发邻居更新来重新计算形状
                    level.neighborChanged(state, updatePos, kaojiaBlock, updatePos, false);
                }
            }
        });

        context.setPacketHandled(true);
    }
}
