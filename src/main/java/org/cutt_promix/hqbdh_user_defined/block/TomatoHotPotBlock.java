package org.cutt_promix.hqbdh_user_defined.block;

public class TomatoHotPotBlock extends AbstractHotPotBlock {
    public TomatoHotPotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String getTopTexturePath() {
        return "hqbdh_user_defined:block/hot_pot_top_tomato";
    }
    @Override
    public String getUnderwaterOverlayTexture() {
        return "hqbdh_user_defined:misc/underwater_tomato";
    }
    @Override
    public int getSurfaceColor() {
        return 0xFFCC3320; // 番茄红
    }

}
