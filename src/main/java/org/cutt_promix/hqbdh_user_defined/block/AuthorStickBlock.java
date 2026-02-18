package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AuthorStickBlock extends Block {

    // 根据你的模型调整碰撞箱
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    public AuthorStickBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
