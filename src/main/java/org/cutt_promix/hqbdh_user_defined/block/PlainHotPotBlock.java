package org.cutt_promix.hqbdh_user_defined.block;

public class PlainHotPotBlock extends AbstractHotPotBlock {
    public PlainHotPotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String getTopTexturePath() {
        return "hqbdh_user_defined:block/hot_pot_top_plain";
    }
    @Override
    public String getUnderwaterOverlayTexture() {
        return "hqbdh_user_defined:misc/underwater_plain";
    }
    @Override
    public int getSurfaceColor() {
        return 0xFFE6D9B8; // 淡黄色（清汤）
    }

    @Override
    public boolean canMixWithSpicy() {
        return true; // 清汤可以和红汤混合成鸳鸯锅
    }
}
