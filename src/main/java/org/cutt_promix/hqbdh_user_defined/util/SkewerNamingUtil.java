package org.cutt_promix.hqbdh_user_defined.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/**
 * 签子命名工具类
 * 根据槽位物品组合生成名称
 * 空槽位视为"空气"原料
 */
public class SkewerNamingUtil {

    // 空气的特殊标识符
    private static final String AIR_KEY = "minecraft:air";
    private static final String AIR_NAME_CN = "空气";
    private static final String AIR_NAME_EN = "Air";

    /**
     * 根据槽位物品生成签子名称
     * @param slotItems 5个槽位的物品列表
     */
    public static Component generateSkewerName(List<ItemStack> slotItems) {
        // 确保有5个槽位
        while (slotItems.size() < 5) {
            slotItems.add(ItemStack.EMPTY);
        }

        // 统计物品种类和数量（包括空气）
        Map<String, Integer> itemCounts = new LinkedHashMap<>();
        Map<String, ItemStack> itemSamples = new HashMap<>();

        for (ItemStack stack : slotItems) {
            String key;
            if (stack.isEmpty()) {
                // 空槽位视为空气
                key = AIR_KEY;
            } else {
                key = stack.getItem().getDescriptionId();
                itemSamples.putIfAbsent(key, stack);
            }
            itemCounts.merge(key, 1, Integer::sum);
        }

        // 根据语言选择命名规则
        if (isChineseLanguage()) {
            return generateChineseName(itemCounts, itemSamples);
        } else {
            return generateEnglishName(itemCounts, itemSamples);
        }
    }

    /**
     * 检查是否为中文语言
     */
    private static boolean isChineseLanguage() {
        try {
            String lang = Minecraft.getInstance().getLanguageManager().getSelected();
            return lang != null && lang.startsWith("zh");
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取物品显示名称
     */
    private static String getItemName(String key, Map<String, ItemStack> itemSamples, boolean isChinese) {
        // 空气特殊处理
        if (AIR_KEY.equals(key)) {
            return isChinese ? AIR_NAME_CN : AIR_NAME_EN;
        }

        ItemStack sample = itemSamples.get(key);
        if (sample != null) {
            String fullName = sample.getHoverName().getString();
            // 移除前缀
            if (isChinese && fullName.startsWith("烤")) {
                fullName = fullName.substring(1);
            } else if (!isChinese && fullName.startsWith("Cooked ")) {
                fullName = fullName.substring(7);
            }
            return fullName;
        }
        return isChinese ? "未知" : "Unknown";
    }

    /**
     * 生成中文名称
     */
    private static Component generateChineseName(Map<String, Integer> itemCounts,
                                                 Map<String, ItemStack> itemSamples) {
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(itemCounts.entrySet());
        // 按数量降序排序，空气放最后
        sorted.sort((a, b) -> {
            if (a.getKey().equals(AIR_KEY)) return 1;
            if (b.getKey().equals(AIR_KEY)) return -1;
            return b.getValue().compareTo(a.getValue());
        });

        int typeCount = sorted.size();
        StringBuilder name = new StringBuilder();

        // 检查是否全是空气
        if (typeCount == 1 && sorted.get(0).getKey().equals(AIR_KEY)) {
            return Component.literal("空签子");
        }

        // 11111 - 5种不同原料（包括空气）
        if (typeCount == 5) {
            return Component.literal("什锦串");
        }

        // 根据组合类型生成名称
        if (typeCount == 1) {
            // 5 - 单一原料
            String itemName = getItemName(sorted.get(0).getKey(), itemSamples, true);
            name.append(itemName).append("串");
        }
        else if (typeCount == 2) {
            String majorName = getItemName(sorted.get(0).getKey(), itemSamples, true);
            String minorName = getItemName(sorted.get(1).getKey(), itemSamples, true);
            // 41 或 32
            name.append(majorName).append(minorName).append("串");
        }
        else if (typeCount == 3) {
            int first = sorted.get(0).getValue();
            int second = sorted.get(1).getValue();
            int third = sorted.get(2).getValue();

            String name1 = getItemName(sorted.get(0).getKey(), itemSamples, true);
            String name2 = getItemName(sorted.get(1).getKey(), itemSamples, true);
            String name3 = getItemName(sorted.get(2).getKey(), itemSamples, true);

            if (first == 3 && second == 1 && third == 1) {
                // 311
                name.append("秘境珍馐").append(name1).append("三绽")
                        .append(name2).append(name3).append("幻光串");
            } else if (first == 2 && second == 2 && third == 1) {
                // 221
                name.append("双生").append(name1).append(name2)
                        .append("双星").append(name3).append("流星串");
            } else {
                // 其他3原料组合
                name.append(name1).append(name2).append(name3).append("串");
            }
        }
        else if (typeCount == 4) {
            // 2111
            String name1 = getItemName(sorted.get(0).getKey(), itemSamples, true);
            String name2 = getItemName(sorted.get(1).getKey(), itemSamples, true);
            String name3 = getItemName(sorted.get(2).getKey(), itemSamples, true);
            String name4 = getItemName(sorted.get(3).getKey(), itemSamples, true);

            name.append("霓虹").append(name1).append("双闪")
                    .append(name2).append(name3).append(name4).append("流光串");
        }
        else {
            // 默认情况
            for (Map.Entry<String, Integer> entry : sorted) {
                name.append(getItemName(entry.getKey(), itemSamples, true));
            }
            name.append("串");
        }

        return Component.literal(name.toString());
    }

    /**
     * 生成英文名称
     * 格式: Item1 and Item2 and Item3 Skewer
     */
    private static Component generateEnglishName(Map<String, Integer> itemCounts,
                                                 Map<String, ItemStack> itemSamples) {
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(itemCounts.entrySet());
        // 按数量降序排序，空气放最后
        sorted.sort((a, b) -> {
            if (a.getKey().equals(AIR_KEY)) return 1;
            if (b.getKey().equals(AIR_KEY)) return -1;
            return b.getValue().compareTo(a.getValue());
        });

        // 检查是否全是空气
        if (sorted.size() == 1 && sorted.get(0).getKey().equals(AIR_KEY)) {
            return Component.literal("Empty Skewer");
        }

        StringBuilder name = new StringBuilder();
        boolean first = true;

        for (Map.Entry<String, Integer> entry : sorted) {
            if (!first) {
                name.append(" and ");
            }
            String itemName = getItemName(entry.getKey(), itemSamples, false);
            name.append(itemName);
            first = false;
        }
        name.append(" Skewer");

        return Component.literal(name.toString());
    }
}
