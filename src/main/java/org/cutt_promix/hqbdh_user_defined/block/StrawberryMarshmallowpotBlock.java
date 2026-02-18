package org.cutt_promix.hqbdh_user_defined.block;

public class StrawberryMarshmallowpotBlock extends AbstractHotPotBlock {
    public StrawberryMarshmallowpotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String getTopTexturePath() {
        return "hqbdh_user_defined:block/hot_pot_top_strawberry_marshmallow_pot";
    }
    @Override
    public String getUnderwaterOverlayTexture() {
        return "hqbdh_user_defined:misc/underwater_strawberry";
    }
    @Override
    public int getSurfaceColor() {
        return 0xFFFF8FAB; // 粉红色
    }


}