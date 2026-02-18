package org.cutt_promix.hqbdh_user_defined.sound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.config.ModConfigHandler;
import org.cutt_promix.hqbdh_user_defined.registry.ModSounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 食物音乐管理器
 *
 * 查找优先级:
 *   0. 静音检查 (sound_mappings.json 中设为 "none")
 *   1. 手动物品映射 (sound_mappings.json)
 *   2. 手动标签映射 (sound_mappings.json)
 *   3. 外部自动映射 (food_music/ 目录)  ← 外部优先
 *   4. 内置声音 (JAR 中打包)
 */
public class FoodSoundManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("FoodSoundManager");
    private static final String SOUND_PREFIX = "food.";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // 静音标记
    private static final String MUTE_MARKER = "none";

    // 资源包根目录 (游戏目录/food_music)
    private static Path RESOURCE_PACK_ROOT;
    // 声音文件基础目录 (food_music/assets/hqbdh_user_defined/sounds/food)
    private static Path SOUNDS_BASE_FOLDER;
    // sounds.json 路径 (外部资源包的)
    private static Path SOUNDS_JSON_PATH;
    // 映射配置文件
    private static Path MAPPINGS_FILE;

    // 物品ID到声音名的手动映射
    private static final Map<String, String> ITEM_TO_SOUND = new HashMap<>();
    // 标签到声音名的映射
    private static final Map<String, String> TAG_TO_SOUND = new HashMap<>();
    // 被用户显式静音的物品集合
    private static final Set<String> MUTED_ITEMS = new HashSet<>();
    // 被用户显式静音的标签集合
    private static final Set<String> MUTED_TAGS = new HashSet<>();

    // 已发现的【外部】声音文件映射
    // Key: "modid:itemname" (如 "minecraft:apple")
    // Value: "modid/itemname" (声音路径，如 "minecraft/apple")
    private static final Map<String, String> DISCOVERED_SOUNDS = new HashMap<>();

    private static boolean directoriesInitialized = false;

    // ==================== 延迟播放队列 ====================
    private static final Queue<ScheduledSound> SCHEDULED_SOUNDS = new ConcurrentLinkedQueue<>();

    private static class ScheduledSound {
        final Player player;
        final ItemStack item;
        int ticksRemaining;

        ScheduledSound(Player player, ItemStack item, int delay) {
            this.player = player;
            this.item = item;
            this.ticksRemaining = delay;
        }
    }

    /**
     * 初始化目录结构（在资源包加载前调用）
     */
    public static void initDirectories() {
        if (directoriesInitialized) return;

        try {
            Path gameDir = FMLPaths.GAMEDIR.get();
            RESOURCE_PACK_ROOT = gameDir.resolve("food_music");
            SOUNDS_BASE_FOLDER = RESOURCE_PACK_ROOT
                    .resolve("assets")
                    .resolve(Hqbdh_user_defined.MODID)
                    .resolve("sounds")
                    .resolve("food");
            SOUNDS_JSON_PATH = RESOURCE_PACK_ROOT
                    .resolve("assets")
                    .resolve(Hqbdh_user_defined.MODID)
                    .resolve("sounds.json");
            MAPPINGS_FILE = RESOURCE_PACK_ROOT.resolve("sound_mappings.json");

            // 创建目录结构
            createDirectoryStructure();

            directoriesInitialized = true;
            LOGGER.info("[FoodSoundManager] 目录结构初始化完成");
        } catch (Exception e) {
            LOGGER.error("[FoodSoundManager] 目录初始化失败", e);
        }
    }

    /**
     * 完整初始化（在 commonSetup 中调用）
     */
    public static void init() {
        if (!directoriesInitialized) {
            initDirectories();
        }

        try {
            // 加载手动映射配置
            loadMappings();

            // 扫描外部声音文件并生成外部 sounds.json
            scanAndGenerateSoundsJson();

            LOGGER.info("[FoodSoundManager] 初始化完成");
            LOGGER.info("[FoodSoundManager] 外部声音文件夹: {}", SOUNDS_BASE_FOLDER);
            LOGGER.info("[FoodSoundManager] 已发现 {} 个外部声音文件", DISCOVERED_SOUNDS.size());
            LOGGER.info("[FoodSoundManager] 已注册 {} 个内置声音", ModSounds.getBuiltinFoodSoundNames().size());
        } catch (Exception e) {
            LOGGER.error("[FoodSoundManager] 初始化失败", e);
        }
    }

    /**
     * 创建完整的目录结构
     */
    private static void createDirectoryStructure() throws IOException {
        if (!Files.exists(SOUNDS_BASE_FOLDER)) {
            Files.createDirectories(SOUNDS_BASE_FOLDER);
            LOGGER.info("[FoodSoundManager] 创建目录: {}", SOUNDS_BASE_FOLDER);
        }

        Path minecraftFolder = SOUNDS_BASE_FOLDER.resolve("minecraft");
        if (!Files.exists(minecraftFolder)) {
            Files.createDirectories(minecraftFolder);
            LOGGER.info("[FoodSoundManager] 创建示例目录: {}", minecraftFolder);
        }

        // 创建 pack.mcmeta
        Path packMcmeta = RESOURCE_PACK_ROOT.resolve("pack.mcmeta");
        if (!Files.exists(packMcmeta)) {
            JsonObject pack = new JsonObject();
            JsonObject packInfo = new JsonObject();
            packInfo.addProperty("pack_format", 15);
            packInfo.addProperty("description", "食物音乐资源包 - 外部自定义（优先级高于内置）");
            pack.add("pack", packInfo);
            try (Writer writer = Files.newBufferedWriter(packMcmeta)) {
                GSON.toJson(pack, writer);
            }
            LOGGER.info("[FoodSoundManager] 创建 pack.mcmeta");
        }

        Path readme = RESOURCE_PACK_ROOT.resolve("README.txt");
        if (!Files.exists(readme)) {
            createReadmeFile(readme);
        }

        if (!Files.exists(MAPPINGS_FILE)) {
            createDefaultMappings();
        }
    }

    /**
     * 创建说明文件
     */
    private static void createReadmeFile(Path readme) throws IOException {
        List<String> lines = Arrays.asList(
                "===========================================",
                "       食物音乐系统 使用说明",
                "===========================================",
                "",
                "【重要说明】",
                "模组已内置部分食物音乐，开箱即用！",
                "本目录(food_music)用于【自定义/覆盖】音乐。",
                "此处的文件优先级高于模组内置音乐。",
                "",
                "【文件夹结构 - 多模组支持】",
                "food_music/",
                "├── pack.mcmeta          (资源包信息，勿删)",
                "├── sound_mappings.json  (手动映射配置，可选)",
                "├── README.txt           (本说明文件)",
                "└── assets/",
                "    └── hqbdh_user_defined/",
                "        ├── sounds.json  (自动生成，勿手动修改)",
                "        └── sounds/",
                "            └── food/",
                "                ├── minecraft/     ← 原版物品声音",
                "                │   ├── apple.ogg",
                "                │   └── cooked_beef.ogg",
                "                ├── farmersdelight/ ← 农夫乐事模组声音",
                "                │   └── tomato.ogg",
                "                └── {其他模组ID}/   ← 其他模组声音",
                "",
                "【自动映射规则】",
                "声音文件会自动匹配对应的物品：",
                "  - sounds/food/minecraft/apple.ogg → minecraft:apple",
                "  - sounds/food/farmersdelight/tomato.ogg → farmersdelight:tomato",
                "",
                "【优先级说明】",
                "外部(本目录) > 模组内置",
                "如果你在此目录放了 minecraft/apple.ogg，",
                "它会覆盖模组内置的 apple 声音。",
                "",
                "【静音功能】",
                "编辑 sound_mappings.json，将值设为 \"none\" 可禁用某个食物声音：",
                "{",
                "  \"items\": {",
                "    \"minecraft:rotten_flesh\": \"none\"",
                "  }",
                "}",
                "",
                "【注意事项】",
                "- 只支持 .ogg 格式",
                "- 文件名使用小写英文和下划线",
                "- 修改后需要重载资源包 (F3+T) 或重启游戏",
                "- 音乐只有自己能听到，其他玩家听不到"
        );
        Files.write(readme, lines);
        LOGGER.info("[FoodSoundManager] 创建 README.txt");
    }

    /**
     * 创建默认映射配置
     */
    private static void createDefaultMappings() throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("_comment1", "手动映射配置（可选）- 自动映射已支持，此文件用于特殊映射");
        root.addProperty("_comment2", "将值设为 \"none\" 可以禁用某个食物的声音（包括内置声音）");

        JsonObject items = new JsonObject();
        items.addProperty("_example_minecraft:enchanted_golden_apple", "minecraft/golden_apple");
        items.addProperty("_example_mute_minecraft:rotten_flesh", "none");
        root.add("items", items);

        JsonObject tags = new JsonObject();
        tags.addProperty("_example_minecraft:flowers", "generic/flower");
        root.add("tags", tags);

        try (Writer writer = Files.newBufferedWriter(MAPPINGS_FILE)) {
            GSON.toJson(root, writer);
        }
        LOGGER.info("[FoodSoundManager] 创建默认 sound_mappings.json");
    }

    /**
     * 加载映射配置
     */
    private static void loadMappings() {
        ITEM_TO_SOUND.clear();
        TAG_TO_SOUND.clear();
        MUTED_ITEMS.clear();
        MUTED_TAGS.clear();

        if (!Files.exists(MAPPINGS_FILE)) {
            return;
        }

        try (Reader reader = Files.newBufferedReader(MAPPINGS_FILE)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root != null && root.has("items")) {
                JsonObject items = root.getAsJsonObject("items");
                for (String key : items.keySet()) {
                    if (key.startsWith("_")) continue;
                    String value = items.get(key).getAsString();
                    if (MUTE_MARKER.equalsIgnoreCase(value)) {
                        MUTED_ITEMS.add(key);
                        LOGGER.info("[FoodSoundManager] 物品已静音: {}", key);
                    } else {
                        ITEM_TO_SOUND.put(key, value);
                    }
                }
            }
            if (root != null && root.has("tags")) {
                JsonObject tags = root.getAsJsonObject("tags");
                for (String key : tags.keySet()) {
                    if (key.startsWith("_")) continue;
                    String value = tags.get(key).getAsString();
                    if (MUTE_MARKER.equalsIgnoreCase(value)) {
                        MUTED_TAGS.add(key);
                        LOGGER.info("[FoodSoundManager] 标签已静音: {}", key);
                    } else {
                        TAG_TO_SOUND.put(key, value);
                    }
                }
            }
            LOGGER.info("[FoodSoundManager] 加载手动映射: {} 个物品, {} 个标签, 静音: {} 物品 + {} 标签",
                    ITEM_TO_SOUND.size(), TAG_TO_SOUND.size(), MUTED_ITEMS.size(), MUTED_TAGS.size());
        } catch (Exception e) {
            LOGGER.error("[FoodSoundManager] 加载映射配置失败", e);
        }
    }

    /**
     * 扫描外部声音文件并生成外部 sounds.json
     */
    private static void scanAndGenerateSoundsJson() {
        DISCOVERED_SOUNDS.clear();

        if (!Files.exists(SOUNDS_BASE_FOLDER)) {
            // 即使没有外部声音，也要确保外部 sounds.json 不会覆盖内置的
            generateSoundsJson();
            return;
        }

        try (DirectoryStream<Path> modDirs = Files.newDirectoryStream(SOUNDS_BASE_FOLDER)) {
            for (Path modDir : modDirs) {
                if (!Files.isDirectory(modDir)) continue;
                String modId = modDir.getFileName().toString();

                try (DirectoryStream<Path> oggFiles = Files.newDirectoryStream(modDir, "*.ogg")) {
                    for (Path oggFile : oggFiles) {
                        String fileName = oggFile.getFileName().toString();
                        String itemName = fileName.substring(0, fileName.length() - 4);
                        String itemKey = modId + ":" + itemName;
                        String soundPath = modId + "/" + itemName;
                        DISCOVERED_SOUNDS.put(itemKey, soundPath);
                        LOGGER.info("[FoodSoundManager] 发现外部声音: {} -> {}", itemKey, soundPath);
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error("[FoodSoundManager] 扫描声音文件失败", e);
        }

        generateSoundsJson();
    }

    /**
     * 生成外部 sounds.json 文件
     *
     * 【关键】只包含外部发现的声音，不重复定义内置声音
     * 如果外部没有任何 ogg 文件，生成空的 sounds.json（避免覆盖内置的）
     */
    private static void generateSoundsJson() {
        try {
            JsonObject root = new JsonObject();

            for (Map.Entry<String, String> entry : DISCOVERED_SOUNDS.entrySet()) {
                String soundPath = entry.getValue();
                String eventName = "food." + soundPath.replace("/", ".");

                JsonObject soundEntry = new JsonObject();
                soundEntry.addProperty("category", "master");
                // 【关键】设置 replace 为 true，这样外部声音会覆盖内置同名声音
                soundEntry.addProperty("replace", true);

                JsonArray sounds = new JsonArray();
                JsonObject soundObj = new JsonObject();
                soundObj.addProperty("name", Hqbdh_user_defined.MODID + ":food/" + soundPath);
                soundObj.addProperty("stream", true);
                sounds.add(soundObj);

                soundEntry.add("sounds", sounds);
                root.add(eventName, soundEntry);
            }

            Files.createDirectories(SOUNDS_JSON_PATH.getParent());

            try (Writer writer = Files.newBufferedWriter(SOUNDS_JSON_PATH)) {
                GSON.toJson(root, writer);
            }

            if (DISCOVERED_SOUNDS.isEmpty()) {
                LOGGER.info("[FoodSoundManager] 外部无声音文件，生成空 sounds.json");
            } else {
                LOGGER.info("[FoodSoundManager] 生成外部 sounds.json，包含 {} 个声音", DISCOVERED_SOUNDS.size());
            }
        } catch (IOException e) {
            LOGGER.error("[FoodSoundManager] 生成 sounds.json 失败", e);
        }
    }

    /**
     * 获取物品对应的声音事件
     *
     * 优先级：
     *   0. 静音检查
     *   1. 手动物品映射
     *   2. 手动标签映射
     *   3. 外部自动映射（food_music/ 目录）
     *   4. 内置声音（JAR 中打包，通过 ModSounds 注册）
     */
    @Nullable
    public static SoundEvent getSoundForItem(ItemStack itemStack) {
        if (itemStack.isEmpty()) return null;

        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(itemStack.getItem());
        if (itemId == null) return null;

        String itemIdStr = itemId.toString();

        // ===== 0. 检查是否被用户显式静音 =====
        if (MUTED_ITEMS.contains(itemIdStr)) {
            LOGGER.debug("[FoodSoundManager] 物品已被静音: {}", itemIdStr);
            return null;
        }
        for (String mutedTag : MUTED_TAGS) {
            ResourceLocation tagId = new ResourceLocation(mutedTag);
            TagKey<Item> tag = ItemTags.create(tagId);
            if (itemStack.is(tag)) {
                LOGGER.debug("[FoodSoundManager] 物品被标签静音: {} (标签: {})", itemIdStr, mutedTag);
                return null;
            }
        }

        // ===== 1. 手动物品映射 =====
        if (ITEM_TO_SOUND.containsKey(itemIdStr)) {
            String soundPath = ITEM_TO_SOUND.get(itemIdStr);
            String eventName = SOUND_PREFIX + soundPath.replace("/", ".");
            ResourceLocation soundId = new ResourceLocation(Hqbdh_user_defined.MODID, eventName);

            if (hasExternalSound(soundPath)) {
                LOGGER.debug("[FoodSoundManager] 手动映射->外部声音: {} -> {}", itemIdStr, soundId);
                return SoundEvent.createVariableRangeEvent(soundId);
            }
            SoundEvent registered = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
            if (registered != null) {
                LOGGER.debug("[FoodSoundManager] 手动映射->内置声音: {} -> {}", itemIdStr, soundId);
                return registered;
            }
            return SoundEvent.createVariableRangeEvent(soundId);
        }

        // ===== 2. 手动标签映射 =====
        for (Map.Entry<String, String> entry : TAG_TO_SOUND.entrySet()) {
            ResourceLocation tagId = new ResourceLocation(entry.getKey());
            TagKey<Item> tag = ItemTags.create(tagId);
            if (itemStack.is(tag)) {
                String soundPath = entry.getValue();
                String eventName = SOUND_PREFIX + soundPath.replace("/", ".");
                ResourceLocation soundId = new ResourceLocation(Hqbdh_user_defined.MODID, eventName);

                if (hasExternalSound(soundPath)) {
                    LOGGER.debug("[FoodSoundManager] 标签映射->外部声音: {} -> {}", itemIdStr, soundId);
                    return SoundEvent.createVariableRangeEvent(soundId);
                }
                SoundEvent registered = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
                if (registered != null) {
                    LOGGER.debug("[FoodSoundManager] 标签映射->内置声音: {} -> {}", itemIdStr, soundId);
                    return registered;
                }
                return SoundEvent.createVariableRangeEvent(soundId);
            }
        }

        // ===== 3. 自动映射 =====
        String soundEventName = SOUND_PREFIX + itemId.getNamespace() + "." + itemId.getPath();
        ResourceLocation soundId = new ResourceLocation(Hqbdh_user_defined.MODID, soundEventName);

        // 3a. 优先查外部
        if (DISCOVERED_SOUNDS.containsKey(itemIdStr)) {
            LOGGER.debug("[FoodSoundManager] 自动映射->外部声音: {} -> {}", itemIdStr, soundId);
            return SoundEvent.createVariableRangeEvent(soundId);
        }

        // 3b. 查Forge注册表（内置声音）
        SoundEvent registeredSound = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
        if (registeredSound != null) {
            LOGGER.debug("[FoodSoundManager] 自动映射->内置声音: {} -> {}", itemIdStr, soundId);
            return registeredSound;
        }

        // 3c. 双重保险：检查内置声音名单
        if (ModSounds.isBuiltinFoodSound(soundEventName)) {
            LOGGER.debug("[FoodSoundManager] 自动映射->内置声音(名单): {} -> {}", itemIdStr, soundId);
            return SoundEvent.createVariableRangeEvent(soundId);
        }

        LOGGER.debug("[FoodSoundManager] 未找到声音: {}", itemIdStr);
        return null;
    }

    /**
     * 检查外部资源包中是否存在某个声音路径
     */
    private static boolean hasExternalSound(String soundPath) {
        return DISCOVERED_SOUNDS.containsValue(soundPath);
    }

    // ==================== 客户端播放方法 ====================

    @OnlyIn(Dist.CLIENT)
    public static void playFoodSoundClient(Player player, ItemStack foodItem) {
        if (!ModConfigHandler.isFoodMusicEnabled()) return;

        if (player.level().isClientSide()) {
            SoundEvent sound = getSoundForItem(foodItem);
            if (sound != null) {
                float volume = ModConfigHandler.getFoodMusicVolume();
                LOGGER.info("[FoodSoundManager] 客户端播放声音: {} (音量: {})", sound.getLocation(), volume);
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(sound, 1.0F, volume)
                );
            } else {
                LOGGER.debug("[FoodSoundManager] 未找到食物对应的声音: {}",
                        ForgeRegistries.ITEMS.getKey(foodItem.getItem()));
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static void scheduleSound(Player player, ItemStack item, int delayTicks) {
        SCHEDULED_SOUNDS.add(new ScheduledSound(player, item, delayTicks));
    }

    @OnlyIn(Dist.CLIENT)
    public static void tickScheduledSounds() {
        Iterator<ScheduledSound> iterator = SCHEDULED_SOUNDS.iterator();
        while (iterator.hasNext()) {
            ScheduledSound scheduled = iterator.next();
            scheduled.ticksRemaining--;
            if (scheduled.ticksRemaining <= 0) {
                playFoodSoundClient(scheduled.player, scheduled.item);
                iterator.remove();
            }
        }
    }

    // ==================== 保留但弃用 ====================

    @Deprecated
    public static void playFoodSound(Player player, ItemStack foodItem) {
        if (!ModConfigHandler.isFoodMusicEnabled()) return;
        if (player == null) return;
        if (!player.level().isClientSide()) {
            SoundEvent sound = getSoundForItem(foodItem);
            if (sound != null) {
                float volume = ModConfigHandler.getFoodMusicVolume();
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        sound, SoundSource.MASTER, volume, 1.0f);
            }
        }
    }

    /**
     * 重新加载配置和声音
     */
    public static void reload() {
        loadMappings();
        scanAndGenerateSoundsJson();
        LOGGER.info("[FoodSoundManager] 重新加载完成，外部 {} 个声音，内置 {} 个声音",
                DISCOVERED_SOUNDS.size(), ModSounds.getBuiltinFoodSoundNames().size());
    }

    public static Path getResourcePackRoot() {
        return RESOURCE_PACK_ROOT;
    }

    public static int getDiscoveredSoundCount() {
        return DISCOVERED_SOUNDS.size();
    }

    public static boolean hasSoundForItem(ItemStack stack) {
        return getSoundForItem(stack) != null;
    }
}