package org.cutt_promix.hqbdh_user_defined.block;

public class MilkHotPotBlock extends AbstractHotPotBlock {
    public MilkHotPotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String getTopTexturePath() {
        return "hqbdh_user_defined:block/hot_pot_top_milk";
    }
    @Override
    public String getUnderwaterOverlayTexture() {
        return "hqbdh_user_defined:misc/underwater_milk";
    }

    @Override
    public int getSurfaceColor() {
        return 0xFFF5F0E8; // 乳白色
    }

    @Override
    public boolean canMixWithSpicy() {
        return true; // 牛奶锅也可以和红汤混合成鸳鸯锅
    }

}
