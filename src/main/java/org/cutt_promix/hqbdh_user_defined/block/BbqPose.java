package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.util.StringRepresentable;

/**
 * BBQ签子姿态枚举
 * - VERTICAL: 竖直放置（放在地面/方块顶部）
 * - TILTED: 倾斜放置（放在方块侧面）
 */
public enum BbqPose implements StringRepresentable {
    VERTICAL("vertical"),   // 竖直
    TILTED("tilted");       // 倾斜

    private final String name;

    BbqPose(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    public static BbqPose fromName(String name) {
        for (BbqPose pose : values()) {
            if (pose.name.equals(name)) {
                return pose;
            }
        }
        return VERTICAL;
    }
}
