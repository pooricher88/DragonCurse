package com.madiig.dragoncurse.recipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.Set;

/**
 * Поділ предметів на рідкість (тири) і на ті, що можна / не можна отримати у виживанні.
 * Інгредієнти міняються місцями лише в межах одного тиру.
 */
public final class ItemTiers {
    /** Тир 4 і вище — не перемішується взагалі (легендарні предмети). */
    public static final int LOCKED = 4;

    /** Предмети, яких немає у виживанні. */
    private static final Set<String> NOT_SURVIVAL = Set.of(
            "minecraft:air", "minecraft:bedrock", "minecraft:barrier", "minecraft:command_block",
            "minecraft:chain_command_block", "minecraft:repeating_command_block", "minecraft:command_block_minecart",
            "minecraft:structure_block", "minecraft:structure_void", "minecraft:jigsaw", "minecraft:light",
            "minecraft:debug_stick", "minecraft:knowledge_book", "minecraft:spawner", "minecraft:petrified_oak_slab",
            "minecraft:reinforced_deepslate", "minecraft:budding_amethyst", "minecraft:end_portal_frame",
            "minecraft:farmland", "minecraft:dirt_path", "minecraft:frogspawn", "minecraft:player_head",
            "minecraft:dragon_egg", "minecraft:bundle", "minecraft:chorus_plant", "minecraft:trial_spawner",
            "minecraft:vault"
    );

    /**
     * Предмети, що є результатом крафту, але також природно трапляються у світі
     * (вважаємо їх «сировиною» для перевірки прохідності).
     */
    public static final Set<String> NATURAL = Set.of(
            "minecraft:wheat", "minecraft:slime_ball", "minecraft:honey_bottle", "minecraft:leather",
            "minecraft:bone_meal", "minecraft:glowstone", "minecraft:clay", "minecraft:melon", "minecraft:packed_ice",
            "minecraft:blue_ice", "minecraft:snow_block", "minecraft:snow", "minecraft:hay_block", "minecraft:bone_block",
            "minecraft:stone_bricks", "minecraft:mossy_cobblestone", "minecraft:mossy_stone_bricks",
            "minecraft:cracked_stone_bricks", "minecraft:sandstone", "minecraft:red_sandstone", "minecraft:cut_sandstone",
            "minecraft:chiseled_sandstone", "minecraft:prismarine", "minecraft:prismarine_bricks", "minecraft:dark_prismarine",
            "minecraft:nether_bricks", "minecraft:magma_block", "minecraft:purpur_block", "minecraft:purpur_pillar",
            "minecraft:end_stone_bricks", "minecraft:polished_blackstone_bricks", "minecraft:gilded_blackstone",
            "minecraft:moss_carpet", "minecraft:string", "minecraft:white_wool", 
            "minecraft:dried_kelp_block", "minecraft:mud_bricks", "minecraft:packed_mud", "minecraft:iron_nugget",
            "minecraft:gold_nugget", 
            "minecraft:honeycomb", "minecraft:nether_wart_block",
            "minecraft:warped_wart_block", "minecraft:quartz_block", 
            "minecraft:cobweb", 
            "minecraft:white_carpet", "minecraft:lantern", "minecraft:chain"
    );

    /** Сировина, яку не добути голими руками (потрібні ножиці / Шовковий дотик) — не годиться для перших крафтів. */
    private static final Set<String> HARD_RAW = Set.of(
            "minecraft:ice", "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:mycelium", "minecraft:podzol",
            "minecraft:grass_block", "minecraft:cobweb", "minecraft:dead_bush", "minecraft:fern", "minecraft:large_fern",
            "minecraft:grass", "minecraft:tall_grass", "minecraft:seagrass", "minecraft:vine", "minecraft:glow_lichen",
            "minecraft:bookshelf", "minecraft:turtle_egg", "minecraft:hanging_roots", "minecraft:big_dripleaf",
            "minecraft:small_dripleaf", "minecraft:spore_blossom", "minecraft:mangrove_roots", "minecraft:snow"
    );

    private ItemTiers() {}

    public static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static boolean survivalObtainable(Item item) {
        String id = idOf(item);
        if (NOT_SURVIVAL.contains(id)) return false;
        String p = path(id);
        return !p.endsWith("_spawn_egg") && !p.startsWith("infested_");
    }

    private static String path(String id) {
        int i = id.indexOf(':');
        return i >= 0 ? id.substring(i + 1) : id;
    }

    private static boolean any(String p, String... parts) {
        for (String s : parts) if (p.contains(s)) return true;
        return false;
    }

    /** 0 — звичайні, 1 — незвичайні, 2 — рідкісні, 3 — епічні, 4 — легендарні (не міняються). */
    public static int tierOf(Item item) {
        String id = idOf(item);
        String p = path(id);
        if (HARD_RAW.contains(id) || p.endsWith("_leaves")) return 2;

        if (any(p, "netherite", "nether_star", "echo_shard", "sculk", "shulker", "elytra", "totem",
                "heart_of_the_sea", "dragon_", "end_crystal", "conduit", "beacon", "trident", "enchanted_golden_apple",
                "recovery_compass", "ancient_debris", "music_disc", "disc_fragment", "goat_horn", "sniffer",
                "smithing_template", "lodestone", "respawn_anchor", "heavy_core", "mace", "breeze_rod", "wither_skeleton_skull"))
            return 4;

        if (any(p, "diamond", "emerald", "obsidian", "blaze", "ender_pearl", "ender_eye", "ghast_tear",
                "nautilus", "phantom", "rabbit_foot", "scute", "turtle", "wither", "end_rod", "chorus", "purpur",
                "experience_bottle", "golden_apple", "glistering", "enchanting_table", "jukebox", "name_tag", "saddle"))
            return 3;

        if (any(p, "iron", "gold", "redstone", "lapis", "quartz", "amethyst", "glowstone", "magma", "prismarine",
                "slime", "honey", "ender", "piston", "observer", "comparator", "repeater", "hopper", "dropper",
                "dispenser", "daylight", "compass", "clock", "spyglass", "crossbow", "tnt", "rabbit_hide",
                "fermented", "brewing", "cauldron", "anvil", "rail", "minecart", "lantern", "chain", "bucket",
                "shears", "candle", "calibrated", "target", "beehive", "bee_nest", "lightning_rod", "tinted_glass"))
            return 2;

        if (any(p, "copper", "coal", "charcoal", "glass", "brick", "terracotta", "concrete", "blackstone", "basalt",
                "soul", "netherrack", "warped", "crimson", "shroomlight", "nether_wart", "book", "leather", "gunpowder",
                "clay", "ink_sac", "glow", "map", "paper", "honeycomb", "dye", "wool", "carpet", "banner", "bed",
                "spider_eye", "pufferfish", "tuff", "calcite", "dripstone", "deepslate", "mud", "mangrove", "bamboo",
                "cherry", "moss", "azalea", "lead", "fishing_rod", "bow", "arrow", "flint", "furnace", "smoker",
                "barrel", "composter", "loom", "grindstone", "stonecutter", "cartography", "fletching", "smithing_table",
                "lectern", "campfire", "scaffolding", "item_frame", "painting", "armor_stand", "pumpkin_pie", "cake",
                "cookie", "rabbit_stew", "beetroot_soup", "mushroom_stew", "suspicious", "kelp", "sea_pickle", "egg",
                "feather", "end_stone", "prismarine_shard"))
            return 1;

        return 0;
    }
}
