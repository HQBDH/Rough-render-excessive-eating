package org.cutt_promix.hqbdh_user_defined.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.block.AbstractHotPotBlock;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID, value = Dist.CLIENT)
public class HotPotFluidOverlay {

    private static final Map<Class<? extends Block>, ResourceLocation> OVERLAY_TEXTURES = new HashMap<>();

    private static final ResourceLocation DEFAULT_OVERLAY = new ResourceLocation(
            Hqbdh_user_defined.MODID, "textures/misc/hot_pot_underwater.png");

    // 缓存
    private static BlockState cachedHotPotState = null;
    private static long lastCheckTick = -1;

    /**
     * 仅检查玩家眼睛位置是否在火锅方块内部
     */
    private static BlockState getHotPotBlockAtPlayerEyes() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || player.level() == null) return null;

        long currentTick = player.level().getGameTime();
        if (currentTick == lastCheckTick) {
            return cachedHotPotState;
        }
        lastCheckTick = currentTick;

        // 只检查眼睛位置
        BlockPos eyePos = BlockPos.containing(player.getEyePosition());
        BlockState state = player.level().getBlockState(eyePos);
        if (state.getBlock() instanceof AbstractHotPotBlock) {
            cachedHotPotState = state;
            return state;
        }

        cachedHotPotState = null;
        return null;
    }

    private static ResourceLocation getOverlayTexture(BlockState state) {
        if (state == null) return null;
        Block block = state.getBlock();
        if (!(block instanceof AbstractHotPotBlock hotPotBlock)) {
            return null;
        }

        ResourceLocation registered = OVERLAY_TEXTURES.get(block.getClass());
        if (registered != null) {
            return registered;
        }

        String texturePath = hotPotBlock.getUnderwaterOverlayTexture();
        if (texturePath != null && !texturePath.isEmpty()) {
            if (texturePath.contains(":")) {
                String[] parts = texturePath.split(":");
                return new ResourceLocation(parts[0], "textures/" + parts[1] + ".png");
            }
            return new ResourceLocation(Hqbdh_user_defined.MODID, "textures/" + texturePath + ".png");
        }

        return DEFAULT_OVERLAY;
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        BlockState hotPotState = getHotPotBlockAtPlayerEyes();
        if (hotPotState != null) {
            event.setNearPlaneDistance(0.25f);
            event.setFarPlaneDistance(3.0f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        BlockState hotPotState = getHotPotBlockAtPlayerEyes();
        if (hotPotState != null) {
            Block block = hotPotState.getBlock();

            float r = 0.6f, g = 0.3f, b = 0.2f;

            if (block instanceof AbstractHotPotBlock hotPot) {
                int surfColor = hotPot.getSurfaceColor();
                r = ((surfColor >> 16) & 0xFF) / 255.0f * 0.7f;
                g = ((surfColor >> 8) & 0xFF) / 255.0f * 0.7f;
                b = (surfColor & 0xFF) / 255.0f * 0.7f;
            }

            event.setRed(r);
            event.setGreen(g);
            event.setBlue(b);
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HELMET.type()) {
            return;
        }

        BlockState hotPotState = getHotPotBlockAtPlayerEyes();
        if (hotPotState == null) return;

        ResourceLocation overlayTexture = getOverlayTexture(hotPotState);
        if (overlayTexture == null) return;

        Minecraft mc = Minecraft.getInstance();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.7f);
        RenderSystem.setShaderTexture(0, overlayTexture);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);

        BufferBuilder bufferBuilder = Tesselator.getInstance().getBuilder();
        bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        Matrix4f matrix = event.getGuiGraphics().pose().last().pose();

        float tileScale = 4.0f;
        float u2 = screenWidth / (16.0f * tileScale);
        float v2 = screenHeight / (16.0f * tileScale);

        bufferBuilder.vertex(matrix, 0, screenHeight, 0).uv(0, v2).endVertex();
        bufferBuilder.vertex(matrix, screenWidth, screenHeight, 0).uv(u2, v2).endVertex();
        bufferBuilder.vertex(matrix, screenWidth, 0, 0).uv(u2, 0).endVertex();
        bufferBuilder.vertex(matrix, 0, 0, 0).uv(0, 0).endVertex();

        BufferUploader.drawWithShader(bufferBuilder.end());

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    public static void registerOverlayTexture(Class<? extends AbstractHotPotBlock> blockClass, ResourceLocation texture) {
        OVERLAY_TEXTURES.put(blockClass, texture);
    }
}