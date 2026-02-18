package org.cutt_promix.hqbdh_user_defined.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public class ModKeyBindings {

    public static final String KEY_CATEGORY = "key.categories.hqbdh_user_defined";
    public static final String KEY_SELECTION_MODE = "key.hqbdh_user_defined.selection_mode";

    public static final KeyMapping SELECTION_MODE_KEY = new KeyMapping(
            KEY_SELECTION_MODE,
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            KEY_CATEGORY
    );
}
