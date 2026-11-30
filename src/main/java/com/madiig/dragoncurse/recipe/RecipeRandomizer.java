package com.madiig.dragoncurse.recipe;

import com.madiig.dragoncurse.DragonCurse;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;

import java.lang.ref.WeakReference;
import java.util.*;

/**
 * Перемішує інгредієнти крафтів для кожного світу (за сідом).
 * Форма крафту лишається, але кожен інгредієнт скрізь замінюється на інший
 * (напр. всі палиці → дошки, весь кругляк → земля) в межах однакової рідкості.
 * Перевіряє, що гра лишається прохідною.
 */
public final class RecipeRandomizer {
    public static String lastSummary = "ще не застосовано";
    private static WeakReference<RecipeManager> processed = new WeakReference<>(null);

    /** Предмети, які обов'язково мають крафтитись (інакше генеруємо ще раз). */
    private static final Item[] REQUIRED = {
            Items.CRAFTING_TABLE, Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE,
            Items.DIAMOND_PICKAXE, Items.FURNACE, Items.TORCH, Items.CHEST, Items.BUCKET, Items.FLINT_AND_STEEL,
            Items.ENDER_EYE, Items.BLAZE_POWDER, Items.GOLD_BLOCK, Items.GOLDEN_SWORD, Items.BOOK,
            Items.ENCHANTING_TABLE, Items.ANVIL, Items.BOW, Items.ARROW, Items.SHIELD, Items.BREAD,
            Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.IRON_CHESTPLATE, Items.STICK, Items.OAK_PLANKS,
            Items.PAPER, Items.BOWL, Items.WHITE_BED
    };

    private record Key(String id, Ingredient ing, Set<Item> items) {}

    private RecipeRandomizer() {}

    public static void apply(MinecraftServer server) {
        RecipeManager rm = server.getRecipeManager();
        if (processed.get() == rm) return;
        processed = new WeakReference<>(rm);
        try {
            doApply(server, rm);
        } catch (Throwable t) {
            DragonCurse.LOGGER.error("Не вдалося перемішати крафти", t);
            lastSummary = "помилка: " + t;
        }
    }

    private static boolean randomizable(Recipe<?> r) {
        return r.getType() == RecipeType.CRAFTING
                && (r.getClass() == ShapedRecipe.class || r.getClass() == ShapelessRecipe.class);
    }

    private static String keyOf(Ingredient ing) {
        StringJoiner j = new StringJoiner("|");
        new TreeSet<>(Arrays.stream(ing.getItems()).map(s -> ItemTiers.idOf(s.getItem())).toList()).forEach(j::add);
        return j.toString();
    }

    private static void doApply(MinecraftServer server, RecipeManager rm) {
        long seed = server.overworld().getSeed();
        RegistryAccess ra = server.registryAccess();
        Collection<Recipe<?>> all = rm.getRecipes();

        // ---- збираємо інгредієнти
        Map<String, Key> keys = new TreeMap<>();
        List<Recipe<?>> crafting = new ArrayList<>();
        Set<Item> craftOutputs = new HashSet<>();
        Set<Item> otherOutputs = new HashSet<>();
        for (Recipe<?> r : all) {
            ItemStack res = r.getResultItem(ra);
            if (randomizable(r)) {
                crafting.add(r);
                if (!res.isEmpty()) craftOutputs.add(res.getItem());
                for (Ingredient ing : r.getIngredients()) {
                    if (ing.isEmpty()) continue;
                    String k = keyOf(ing);
                    if (k.isEmpty()) continue;
                    keys.computeIfAbsent(k, kk -> {
                        Set<Item> items = new HashSet<>();
                        for (ItemStack s : ing.getItems()) items.add(s.getItem());
                        return new Key(kk, ing, items);
                    });
                }
            } else if (r.getType() != RecipeType.CRAFTING && !res.isEmpty()) {
                otherOutputs.add(res.getItem());
            } else if (!res.isEmpty()) {
                craftOutputs.add(res.getItem());
            }
        }

        // ---- що можна отримати без крафту
        Set<Item> start = new HashSet<>();
        for (Item it : BuiltInRegistries.ITEM) {
            if (!ItemTiers.survivalObtainable(it)) continue;
            boolean craftedOnly = craftOutputs.contains(it) && !otherOutputs.contains(it)
                    && !ItemTiers.NATURAL.contains(ItemTiers.idOf(it));
            if (!craftedOnly) start.add(it);
        }
        // дошки й палиці отримуються лише крафтом — вони НЕ стартові, щоб перевірка була чесною
        start.remove(Items.STICK);
        for (Item it : BuiltInRegistries.ITEM) if (ItemTiers.idOf(it).endsWith("_planks")) start.remove(it);

        // ---- розкладаємо інгредієнти по пулах (тир + сировина/скрафчене)
        Map<String, List<String>> pools = new TreeMap<>();
        for (Key k : keys.values()) {
            boolean locked = false;
            int tier = Integer.MAX_VALUE;
            boolean raw = false;
            for (Item it : k.items()) {
                if (!ItemTiers.survivalObtainable(it)) locked = true;
                ItemStack def = it.getDefaultInstance();
                if (def.isDamageableItem() || it.getMaxStackSize() == 1) locked = true;
                // тир тегу (напр. «будь-які дошки») = найдешевший предмет у ньому
                tier = Math.min(tier, ItemTiers.tierOf(it));
                if (start.contains(it)) raw = true;
            }
            if (tier == Integer.MAX_VALUE) tier = 0;
            if (locked || tier >= ItemTiers.LOCKED) continue;
            pools.computeIfAbsent(tier + (raw ? "_raw" : "_crafted"), p -> new ArrayList<>()).add(k.id());
        }

        // ---- шукаємо прохідну перестановку
        Map<String, String> mapping = null;
        int attemptUsed = -1;
        for (int attempt = 0; attempt < 400; attempt++) {
            Random rnd = new Random(seed * 1103515245L + attempt * 0x9E3779B97F4A7C15L);
            Map<String, String> m = new HashMap<>();
            for (List<String> pool : pools.values()) {
                List<String> shuffled = new ArrayList<>(pool);
                Collections.shuffle(shuffled, rnd);
                for (int i = 0; i < pool.size(); i++) m.put(pool.get(i), shuffled.get(i));
            }
            if (playable(m, keys, crafting, start, ra, craftOutputs)) {
                mapping = m;
                attemptUsed = attempt;
                break;
            }
        }
        if (mapping == null) {
            lastSummary = "не знайшлося прохідного варіанту — крафти ванільні";
            DragonCurse.LOGGER.warn("[DragonCurse] " + lastSummary);
            return;
        }

        // ---- будуємо нові рецепти
        List<Recipe<?>> out = new ArrayList<>();
        int changed = 0;
        for (Recipe<?> r : all) {
            if (!randomizable(r)) {
                out.add(r);
                continue;
            }
            NonNullList<Ingredient> ings = NonNullList.create();
            for (Ingredient ing : r.getIngredients()) ings.add(mapIng(ing, mapping, keys));
            ItemStack result = r.getResultItem(ra).copy();
            if (r instanceof ShapedRecipe s) {
                out.add(new ShapedRecipe(s.getId(), s.getGroup(), s.category(), s.getWidth(), s.getHeight(), ings, result, s.showNotification()));
            } else if (r instanceof ShapelessRecipe s) {
                out.add(new ShapelessRecipe(s.getId(), s.getGroup(), s.category(), result, ings));
            }
        }
        for (Map.Entry<String, String> e : mapping.entrySet()) if (!e.getKey().equals(e.getValue())) changed++;
        rm.replaceRecipes(out);

        lastSummary = changed + " інгредієнтів замінено (сід " + seed + ", спроба " + attemptUsed + ")";
        DragonCurse.LOGGER.info("[DragonCurse] Крафти перемішано: " + lastSummary);
        int shown = 0;
        for (Map.Entry<String, String> e : new TreeMap<>(mapping).entrySet()) {
            if (e.getKey().equals(e.getValue())) continue;
            if (shown++ > 40) break;
            DragonCurse.LOGGER.info("  " + shorten(e.getKey()) + " -> " + shorten(e.getValue()));
        }

        ClientboundUpdateRecipesPacket pkt = new ClientboundUpdateRecipesPacket(rm.getRecipes());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.connection.send(pkt);
    }

    private static String shorten(String k) {
        return k.length() > 60 ? k.substring(0, 57) + "..." : k;
    }

    private static Ingredient mapIng(Ingredient ing, Map<String, String> mapping, Map<String, Key> keys) {
        if (ing.isEmpty()) return ing;
        String k = keyOf(ing);
        String to = mapping.get(k);
        if (to == null) return ing;
        Key target = keys.get(to);
        return target == null ? ing : target.ing();
    }

    /** Симулюємо прогрес: чи можна з сировини дійти до всіх важливих предметів. */
    private static boolean playable(Map<String, String> m, Map<String, Key> keys, List<Recipe<?>> crafting,
                                    Set<Item> start, RegistryAccess ra, Set<Item> craftOutputs) {
        record View(List<Set<Item>> need, Item out, boolean needsTable) {}
        List<View> views = new ArrayList<>();
        for (Recipe<?> r : crafting) {
            ItemStack res = r.getResultItem(ra);
            if (res.isEmpty()) continue;
            List<Set<Item>> need = new ArrayList<>();
            boolean selfLoop = false;
            for (Ingredient ing : r.getIngredients()) {
                if (ing.isEmpty()) continue;
                String k = keyOf(ing);
                String to = m.getOrDefault(k, k);
                Key key = keys.get(to);
                if (key == null) continue;
                need.add(key.items());
                if (key.items().size() == 1 && key.items().contains(res.getItem())) selfLoop = true;
            }
            if (selfLoop) continue; // рецепт, що вимагає сам себе — марний
            boolean small = r instanceof ShapedRecipe sr ? sr.getWidth() <= 2 && sr.getHeight() <= 2 : need.size() <= 4;
            views.add(new View(need, res.getItem(), !small));
        }
        Set<Item> reach = new HashSet<>(start);
        boolean[] done = new boolean[views.size()];
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = 0; i < views.size(); i++) {
                if (done[i]) continue;
                View v = views.get(i);
                if (v.needsTable() && !reach.contains(Items.CRAFTING_TABLE)) continue;
                boolean ok = true;
                for (Set<Item> need : v.need()) {
                    boolean has = false;
                    for (Item it : need) if (reach.contains(it)) { has = true; break; }
                    if (!has) { ok = false; break; }
                }
                if (ok) {
                    done[i] = true;
                    if (reach.add(v.out())) changed = true;
                }
            }
        }
        for (Item req : REQUIRED) {
            if (craftOutputs.contains(req) && !reach.contains(req)) return false;
        }
        return true;
    }

    public static ResourceLocation idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }
}
