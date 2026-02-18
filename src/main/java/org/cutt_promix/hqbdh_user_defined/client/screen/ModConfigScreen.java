package org.cutt_promix.hqbdh_user_defined.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.cutt_promix.hqbdh_user_defined.config.ModConfigHandler;

public class ModConfigScreen extends Screen {

    private final Screen parentScreen;

    private boolean tempEnabled;
    private double tempVolume;
    private boolean tempShowMessage;

    public ModConfigScreen(Screen parentScreen) {
        super(Component.translatable("config.hqbdh_user_defined.title"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        tempEnabled = ModConfigHandler.FOOD_MUSIC_ENABLED.get();
        tempVolume = ModConfigHandler.FOOD_MUSIC_VOLUME.get();
        tempShowMessage = ModConfigHandler.FOOD_MUSIC_SHOW_MESSAGE.get();

        int centerX = this.width / 2;
        int startY = this.height / 4;

        // ===== 按钮1：启用/禁用食物音乐 =====
        this.addRenderableWidget(CycleButton.onOffBuilder(tempEnabled)
                .create(centerX - 120, startY, 240, 20,
                        Component.translatable("config.hqbdh_user_defined.food_music"),
                        (button, value) -> tempEnabled = value));

        // ===== 按钮2：音量调节 =====
        this.addRenderableWidget(Button.builder(
                        Component.translatable("config.hqbdh_user_defined.volume",
                                String.format("%.1f", tempVolume)),
                        button -> {
                            tempVolume += 0.1;
                            if (tempVolume > 2.05) {
                                tempVolume = 0.0;
                            }
                            tempVolume = Math.round(tempVolume * 10.0) / 10.0;
                            button.setMessage(Component.translatable(
                                    "config.hqbdh_user_defined.volume",
                                    String.format("%.1f", tempVolume)));
                        })
                .bounds(centerX - 120, startY + 28, 240, 20)
                .build());

        // ===== 按钮3：显示消息 =====
        this.addRenderableWidget(CycleButton.onOffBuilder(tempShowMessage)
                .create(centerX - 120, startY + 56, 240, 20,
                        Component.translatable("config.hqbdh_user_defined.show_message"),
                        (button, value) -> tempShowMessage = value));

        // ===== 完成按钮 =====
        this.addRenderableWidget(Button.builder(
                        CommonComponents.GUI_DONE,
                        button -> {
                            saveConfig();
                            this.minecraft.setScreen(parentScreen);
                        })
                .bounds(centerX - 120, startY + 100, 115, 20)
                .build());

        // ===== 取消按钮 =====
        this.addRenderableWidget(Button.builder(
                        CommonComponents.GUI_CANCEL,
                        button -> this.minecraft.setScreen(parentScreen))
                .bounds(centerX + 5, startY + 100, 115, 20)
                .build());
    }

    private void saveConfig() {
        ModConfigHandler.FOOD_MUSIC_ENABLED.set(tempEnabled);
        ModConfigHandler.FOOD_MUSIC_VOLUME.set(tempVolume);
        ModConfigHandler.FOOD_MUSIC_SHOW_MESSAGE.set(tempShowMessage);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.title,
                this.width / 2, this.height / 4 - 20, 0xFFFFFF);

        guiGraphics.drawCenteredString(this.font,
                Component.translatable("config.hqbdh_user_defined.volume_hint"),
                this.width / 2, this.height / 4 + 84, 0xAAAAAA);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parentScreen);
    }
}
