package org.cutt_promix.hqbdh_user_defined.registry;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 统一声音注册
 *
 * 自动从 JAR 内的 sounds.json 读取所有 food.* 声音事件并注册
 * 同时也可手动注册非食物声音
 *
 * 【重要】这是唯一的声音注册类，不要创建其他 DeferredRegister<SoundEvent>
 */
public class ModSounds {

    private static final Logger LOGGER = LoggerFactory.getLogger("ModSounds");
    private static final Gson GSON = new Gson();

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Hqbdh_user_defined.MODID);

    // ==================== 内置声音追踪 ====================
    // 存储所有从 sounds.json 自动注册的内置食物声音事件名
    private static final Set<String> BUILTIN_FOOD_SOUND_NAMES = new HashSet<>();

    // 存储所有已注册的 RegistryObject（防止GC）
    private static final List<RegistryObject<SoundEvent>> REGISTERED_SOUNDS = new ArrayList<>();

    // ==================== 非食物声音（手动注册） ====================
    // 如果你有其他非食物用途的声音，在这里手动注册
    // public static final RegistryObject<SoundEvent> SOME_OTHER_SOUND = registerSound("some_other_sound");

    // ==================== 静态初始化：从 sounds.json 自动注册食物声音 ====================
    static {
        registerFromBuiltinSoundsJson();
    }

    /**
     * 从 JAR 内部的 assets/hqbdh_user_defined/sounds.json 读取
     * 自动注册所有 food.* 开头的声音事件
     */
    private static void registerFromBuiltinSoundsJson() {
        String path = "/assets/" + Hqbdh_user_defined.MODID + "/sounds.json";
        try (InputStream is = ModSounds.class.getResourceAsStream(path)) {
            if (is == null) {
                LOGGER.warn("[ModSounds] 未找到内置 sounds.json: {}", path);
                LOGGER.warn("[ModSounds] 请确保文件位于 src/main/resources/assets/{}/sounds.json",
                        Hqbdh_user_defined.MODID);
                return;
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                JsonObject root = GSON.fromJson(reader, JsonObject.class);
                if (root == null) {
                    LOGGER.warn("[ModSounds] 内置 sounds.json 为空或解析失败");
                    return;
                }

                for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                    String eventName = entry.getKey(); // 如 "food.minecraft.apple"

                    // 注册声音事件
                    RegistryObject<SoundEvent> regObj = SOUND_EVENTS.register(eventName,
                            () -> SoundEvent.createVariableRangeEvent(
                                    new ResourceLocation(Hqbdh_user_defined.MODID, eventName)
                            ));
                    REGISTERED_SOUNDS.add(regObj);

                    // 如果是食物声音，记录到内置集合
                    if (eventName.startsWith("food.")) {
                        BUILTIN_FOOD_SOUND_NAMES.add(eventName);
                    }

                    LOGGER.info("[ModSounds] 注册内置声音: {}:{}", Hqbdh_user_defined.MODID, eventName);
                }

                LOGGER.info("[ModSounds] 共注册 {} 个声音事件（其中 {} 个食物声音）",
                        REGISTERED_SOUNDS.size(), BUILTIN_FOOD_SOUND_NAMES.size());
            }
        } catch (Exception e) {
            LOGGER.error("[ModSounds] 读取内置 sounds.json 失败", e);
        }
    }

    /**
     * 手动注册单个声音（用于非食物声音）
     */
    private static RegistryObject<SoundEvent> registerSound(String name) {
        ResourceLocation id = new ResourceLocation(Hqbdh_user_defined.MODID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    /**
     * 检查某个声音事件名是否是内置的食物声音
     * @param eventName 如 "food.minecraft.apple"
     */
    public static boolean isBuiltinFoodSound(String eventName) {
        return BUILTIN_FOOD_SOUND_NAMES.contains(eventName);
    }

    /**
     * 获取所有内置食物声音名
     */
    public static Set<String> getBuiltinFoodSoundNames() {
        return Collections.unmodifiableSet(BUILTIN_FOOD_SOUND_NAMES);
    }

    /**
     * 在主类构造方法中调用
     */
    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}