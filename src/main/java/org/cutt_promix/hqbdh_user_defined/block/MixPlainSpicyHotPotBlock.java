package org.cutt_promix.hqbdh_user_defined.block;

public class MixPlainSpicyHotPotBlock extends AbstractHotPotBlock {
    public MixPlainSpicyHotPotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String getTopTexturePath() {
        return "hqbdh_user_defined:block/hot_pot_top_mixplain_spicy";
    }
    @Override
    public String getUnderwaterOverlayTexture() {
        return "hqbdh_user_defined:misc/underwater_mixplain_spicy";
    }

    @Override
    public int getSurfaceColor() {
        return 0xFFBB6633; // 红汤+清汤混合色，橙棕色
    }

    /**
     * 鸳鸯锅不参与混合检测（它本身就是混合结果）
     * 但当四周不再有对应的清汤/红汤锅时，需要还原
     * 这个逻辑在 AbstractHotPotBlock.checkAndHandleMixing 中处理
     */
    @Override
    public boolean isMixedPot() {
        return true;
    }
}
